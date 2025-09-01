package com.nuclei.user.service.impl;

import com.nuclei.user.dao.IUserDao;
import com.nuclei.user.dao.IAddressDao;
import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.entity.AddressEntity;
import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.exception.SecurityException;

import com.nuclei.user.service.IAuthenticationService;
import com.nuclei.user.service.ICacheService;
import com.nuclei.user.service.IUserService;
import com.nuclei.user.util.SecurityUtils;
import com.nuclei.user.v1.messages.*;
import com.nuclei.user.validation.CreateUserValidator;
import com.nuclei.user.validation.UpdateUserValidator;
import com.nuclei.user.mapper.UserProtoMapper;
import com.nuclei.user.util.CacheKeyUtil;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;

@Slf4j
@Service
public class UserServiceImpl implements IUserService {

  private final IUserDao userDao;
  private final IAddressDao addressDao;
  private final ICacheService cacheService;
  private final IAuthenticationService authService;
  private final UserProtoMapper protoMapper;
  private final CacheKeyUtil cacheKeyUtil;

  public UserServiceImpl(IUserDao userDao, IAddressDao addressDao, 
                        ICacheService cacheService, IAuthenticationService authService,
                        UserProtoMapper protoMapper, CacheKeyUtil cacheKeyUtil) {
    this.userDao = userDao;
    this.addressDao = addressDao;
    this.cacheService = cacheService;
    this.authService = authService;
    this.protoMapper = protoMapper;
    this.cacheKeyUtil = cacheKeyUtil;
  }

  private static final int DEFAULT_PAGE_SIZE = 20;
  private static final int MAX_PAGE_SIZE = 100;

  @Override
  @Transactional
  public UserEntity createUser(final CreateUserRequest request) {
    CreateUserValidator.validate(request);
    
    final String email = request.getEmail();

    userDao.findByEmailHash(SecurityUtils.sha256Hex(email))
        .ifPresent(existing -> {
          throw new IllegalArgumentException("Email already exists: " + email);
        });

    final UserEntity entity = protoMapper.toEntity(request);
    entity.setUserId(userDao.generateUserId());
    
    final String password = request.getPassword();
    entity.setPasswordHash(SecurityUtils.hashPassword(password));

    final UserEntity saved = userDao.save(entity);

    final UserEntity userWithAddress = addAddressesToUser(saved);

    cacheService.cacheUser(saved.getUserId(), userWithAddress);
    
    return userWithAddress;
  }

  @Override
  @Transactional(readOnly = true)
  public UserEntity getUserById(final GetUserByIdRequest request) {
    if (request.getUserId() == null) {
      throw new IllegalArgumentException("userId cannot be null");
    }

    final String userId = request.getUserId();

    authService.authorizeUserAccess(userId);
    
    log.debug("Getting user by userId: {}", userId);

    UserEntity cachedUser = cacheService.getCachedUser(userId);
    if (cachedUser != null) {
        log.debug("Cache hit for user: {}", userId);
        return cachedUser;
    }

    log.debug("Cache miss for user: {}, fetching from database", userId);

    final UserEntity user = userDao.findByUserIdAndStatusTrue(userId)
        .orElseThrow(
            () -> {
                final var deletedUser = userDao.findByUserId(userId);
                if (deletedUser.isPresent()) {
                    return new NotFoundException("User has been deleted with userId: " + userId);
                } else {
                    return new NotFoundException("User not found with userId: " + userId);
                }
            }
        );

    final UserEntity userWithAddress = addAddressesToUser(user);
    cacheService.cacheUser(userId, userWithAddress);
    
    return userWithAddress;
  }

  @Override
  @Transactional
  public UserEntity updateUser(final UpdateUserRequest request) {
    UpdateUserValidator.validate(request);
    final String userId = request.getUserId();

    authService.authorizeUserAccess(userId);
    
    final UserEntity existing = userDao.findByUserIdAndStatusTrue(userId)
        .orElseThrow(
            () -> {
                final var deletedUser = userDao.findByUserId(userId);
                if (deletedUser.isPresent()) {
                    return new NotFoundException("User has been deleted with userId: " + userId);
                } else {
                    return new NotFoundException("User not found with userId: " + userId);
                }
            }
        );

    if (request.hasFullName()) {
      existing.setFullName(request.getFullName());
    }
    if (request.hasEmail()) {
      existing.setEmail(request.getEmail());
    }
    if (request.hasPhone()) {
      existing.setPhone(request.getPhone());
    }
    if (request.hasGender()) {
      existing.setGender(request.getGender().name());
    }
    if (request.hasRole()) {
      existing.setRole(request.getRole().name());
    }
    if (request.hasPassword()) {
      existing.setPasswordHash(SecurityUtils.hashPassword(request.getPassword()));
    }

    final UserEntity saved = userDao.save(existing);
    final UserEntity updatedUser = addAddressesToUser(saved);

    cacheService.cacheUser(userId, updatedUser);
    cacheService.invalidateUserListCaches();
    
    return updatedUser;
  }

  @Override
  @Transactional
  public boolean deleteUser(final DeleteUserRequest request) {
    if (request.getUserId() == null) {
      throw new IllegalArgumentException("userId cannot be null");
    }

    final String userId = request.getUserId();

    authService.authorizeUserAccess(userId);
    
    final UserEntity user = userDao.findByUserIdAndStatusTrue(userId)
        .orElseThrow(
            () -> new NotFoundException("User not found or has been deleted with userId: " + userId)
        );
    
    user.setStatus(Boolean.FALSE);
    userDao.save(user);

    cacheService.invalidateAllCachesForUser(userId);
    
    return true;
  }

  @Override
  @Transactional(readOnly = true)
  public Page<UserEntity> listUsers(ListUsersRequest request) {
    final int page = request.getPage();
    final int pageSize = request.getPageSize() > 0 ? Math.min(request.getPageSize(), MAX_PAGE_SIZE) : DEFAULT_PAGE_SIZE;
    final String roleFilter = request.getRoleFilter() != UserRole.DUMMY_USER_ROLE ? request.getRoleFilter().name() : null;
    
    if (page < 0) {
      throw new IllegalArgumentException("Page number cannot be negative");
    }

    if (!authService.isAdmin()) {
      throw new SecurityException("Access denied: user listing requires admin privileges");
    }

    final String cacheKey = buildUserListCacheKey(page, pageSize, roleFilter);

    Page<UserEntity> cachedUsers = cacheService.getCachedUserList(cacheKey, page, pageSize, roleFilter);
    if (cachedUsers != null) {
      log.debug("Cache hit for user list with key: {}", cacheKey);
      return cachedUsers;
    }

    log.debug("Cache miss for user list with key: {}, fetching from database", cacheKey);

    final PageRequest pageable = PageRequest.of(page, pageSize);
    final Page<UserEntity> pageEntities;
    
    if (roleFilter != null && !roleFilter.isEmpty()) {
      pageEntities = userDao.findByRoleAndStatusTrue(roleFilter, pageable);
    } else {
      pageEntities = userDao.findByStatusTrue(pageable);
    }

    final List<UserEntity> result = pageEntities.getContent();

    final List<UserEntity> userWithAddress = result.stream()
        .map(this::addAddressesToUser)
        .collect(Collectors.toList());
    
    final Page<UserEntity> userPage = new PageImpl<>(userWithAddress, pageable, pageEntities.getTotalElements());

    cacheService.cacheUserList(cacheKey, userPage);
    
    return userPage;
  }

  /**
   * Build cache key for user list based on pagination and filters
   */
  private String buildUserListCacheKey(int page, int pageSize, String roleFilter) {
    StringBuilder keyBuilder = new StringBuilder();
    keyBuilder.append("page:").append(page)
             .append(":size:").append(pageSize);
    
    if (roleFilter != null && !roleFilter.trim().isEmpty()) {
      keyBuilder.append(":role:").append(roleFilter.toLowerCase());
    }
    
    return keyBuilder.toString();
  }

  @Override
  @Transactional
  public AddressEntity addAddressToUser(final AddAddressToUserRequest request) {
    if (request.getUserId() == null) {
      throw new IllegalArgumentException("userId cannot be null");
    }
    
    final String userId = request.getUserId();
    final Address address = request.getAddress();

    authService.authorizeUserAccess(userId);
    
    final UserEntity user = userDao.findByUserIdAndStatusTrue(userId)
        .orElseThrow(
            () -> {

                final var deletedUser = userDao.findByUserId(userId);
                if (deletedUser.isPresent()) {
                    return new NotFoundException("User has been deleted with userId: " + userId);
                } else {
                    return new NotFoundException("User not found with userId: " + userId);
                }
            }
        );
    final AddressEntity entity = protoMapper.toEntity(address);
    entity.setUser(user);
    final AddressEntity saved = addressDao.save(entity);

    final UserEntity updatedUser = addAddressesToUser(user);

    cacheService.cacheUser(userId, updatedUser);

    cacheService.cacheAddress(saved.getId().toString(), saved);

    cacheService.invalidateAllCachesForUser(userId);
    
    return saved;
  }

  @Override
  @Transactional(readOnly = true)
  public List<AddressEntity> listAddressesByUser(final ListAddressesByUserRequest request) {
    if (request.getUserId() == null) {
      throw new IllegalArgumentException("userId cannot be null");
    }
    
    final String userId = request.getUserId();

    authService.authorizeUserAccess(userId);

    String cacheKey = cacheKeyUtil.buildAddressListCacheKey(userId);
    List<AddressEntity> cachedAddresses = cacheService.getCachedAddressList(cacheKey);
    if (cachedAddresses != null) {
      log.debug("Cache hit for address list with key: {}", cacheKey);
      return cachedAddresses;
    }

    log.debug("Cache miss for address list with key: {}, fetching from database", cacheKey);

    final UserEntity user = userDao.findByUserIdAndStatusTrue(userId)
        .orElseThrow(
            () -> {
                final var deletedUser = userDao.findByUserId(userId);
                if (deletedUser.isPresent()) {
                    return new NotFoundException("User has been deleted with userId: " + userId);
                } else {
                    return new NotFoundException("User not found with userId: " + userId);
                }
            }
        );
    final List<AddressEntity> entities = addressDao.findByUserAndStatusTrue(user);

    cacheService.cacheAddressList(cacheKey, entities);
    
    return entities;
  }



  /**
   * Add addresses to user entity.
   * Loads addresses from the database and sets them on the user entity.
   * Ensures addresses are always mutable lists for proper proto mapping.
   * 
   * @param entity the user entity to add addresses to.
   * @return the user entity with addresses loaded as mutable lists
   */
  private UserEntity addAddressesToUser(final UserEntity entity) {
    if (entity == null) {
      return null;
    }
    
    try {
      log.debug("Loading addresses for user: {}", entity.getUserId());

      List<AddressEntity> addresses = addressDao.findByUserAndStatusTrue(entity);
      
      log.debug("Found {} addresses for user: {}", addresses.size(), entity.getUserId());

      if (addresses == null) {
        addresses = new ArrayList<>();
      } else if (!(addresses instanceof ArrayList)) {
        addresses = new ArrayList<>(addresses);
      }
      
      entity.setAddresses(addresses);
      log.debug("Successfully loaded {} addresses for user: {}", addresses.size(), entity.getUserId());
    } catch (Exception e) {
      log.error("Failed to load addresses for user: {} - continuing without addresses", entity.getUserId(), e);
      entity.setAddresses(new ArrayList<>());
    }
    
    return entity;
  }

}
