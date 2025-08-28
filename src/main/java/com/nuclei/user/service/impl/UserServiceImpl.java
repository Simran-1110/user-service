package com.nuclei.user.service.impl;

import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.entity.AddressEntity;
import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.mapper.UserProtoMapper;
import com.nuclei.user.repository.JpaUserRepository;
import com.nuclei.user.repository.JpaAddressRepository;
import com.nuclei.user.service.IUserService;
import com.nuclei.user.service.ICacheService;
import com.nuclei.user.v1.messages.User;
import com.nuclei.user.v1.messages.Address;
import com.nuclei.user.v1.messages.LoginRequest;
import com.nuclei.user.v1.messages.LoginResponse;
import com.nuclei.user.v1.messages.CreateUserRequest;
import com.nuclei.user.v1.messages.UpdateUserRequest;
import com.nuclei.user.validation.CreateUserValidator;
import com.nuclei.user.validation.LoginRequestValidator;
import com.nuclei.user.validation.UpdateUserValidator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.nuclei.user.util.PasswordHashUtil;
import com.nuclei.user.util.JwtUtil;
import com.nuclei.user.grpc.AuthServerInterceptor;
import com.nuclei.user.grpc.AuthContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class UserServiceImpl implements IUserService {

  private static final Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);

  private final JpaUserRepository userRepository;
  private final JpaAddressRepository addressRepository;
  private final UserProtoMapper mapper;
  private final ICacheService cacheService;

  public UserServiceImpl(
      final JpaUserRepository userRepository,
      final JpaAddressRepository addressRepository,
      final UserProtoMapper mapper,
      final ICacheService cacheService
  ) {
    this.userRepository = userRepository;
    this.addressRepository = addressRepository;
    this.mapper = mapper;
    this.cacheService = cacheService;
  }

  @Override
  @Transactional
  public User createUser(final CreateUserRequest request) {
    CreateUserValidator.validate(request);
    final String email = request.getEmail();
    
    // Check if email already exists
    userRepository.findByEmailHash(com.nuclei.user.util.HashUtil.sha256Hex(email))
        .ifPresent(existing -> {
          throw new IllegalArgumentException("Email already exists: " + email);
        });

    // Map to entity
    final UserEntity entity = mapper.toEntity(
        User.newBuilder()
            .setFullName(request.getFullName())
            .setEmail(request.getEmail())
            .setPhone(request.getPhone())
            .setGender(request.getGender())
            .setRole(request.getRole())
            .build()
    );

    final String password = request.getPassword();
    entity.setPasswordHash(PasswordHashUtil.hashPassword(password));

    final UserEntity saved = userRepository.save(entity);
    final User createdUser = enrichWithAddresses(mapper.toProto(saved), saved);
    
    // Cache the base user (without addresses) to avoid serialization issues
    cacheService.cacheUser(saved.getUserId(), mapper.toProto(saved));
    
    return createdUser;
  }


  @Override
  @Transactional(readOnly = true)
  public User getUserById(final String userId) {
    if (userId == null) {
      throw new IllegalArgumentException("userId cannot be null");
    }

    logger.debug("Getting user by userId: {}", userId);

    // Try to get from cache first
    User cachedUser = cacheService.getCachedUser(userId);
    if (cachedUser != null) {
        logger.debug("Cache hit for user: {}", userId);
        // Always enrich cached user with addresses (don't cache the enriched version)
        final UserEntity userEntity = userRepository.findByUserIdAndStatusTrue(userId)
            .orElseThrow(
                () -> new NotFoundException("User not found or has been deleted with userId: " + userId)
            );
        return enrichWithAddresses(cachedUser, userEntity);
    }

    logger.debug("Cache miss for user: {}, fetching from database", userId);
    
    // Fetch from database if not in cache
    final UserEntity user = userRepository.findByUserIdAndStatusTrue(userId)
        .orElseThrow(
            () -> new NotFoundException("User not found or has been deleted with userId: " + userId)
        );
    
    final User userProto = enrichWithAddresses(mapper.toProto(user), user);
    
    // Cache the base entity (without addresses) for future requests to avoid serialization issues
    cacheService.cacheUser(userId, mapper.toProto(user));
    
    return userProto;
  }

  @Override
  @Transactional
  public User updateUser(final UpdateUserRequest request) {

    UpdateUserValidator.validate(request);
    final String userId = request.getUserId();
    final UserEntity existing = userRepository.findByUserIdAndStatusTrue(userId)
        .orElseThrow(
            () -> new NotFoundException("User not found or has been deleted with userId: " + userId)
        );

    // Authorization check: only same user or admin/super_admin can update
    final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
    if (auth == null) {
      throw new IllegalArgumentException("Missing/invalid token");
    }

    final boolean allowed = "ADMIN".equals(auth.getRole()) || "SUPER_ADMIN".equals(auth.getRole());
    if (!allowed && !userId.equals(auth.getUserId())) {
      throw new IllegalArgumentException("Forbidden");
    }

    // Update fields if provided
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
      existing.setPasswordHash(PasswordHashUtil.hashPassword(request.getPassword()));
    }

    final UserEntity saved = userRepository.save(existing);
    final User updatedUser = enrichWithAddresses(mapper.toProto(saved), saved);
    
    // Update cache with the base user (without addresses) to avoid serialization issues
    cacheService.cacheUser(userId, mapper.toProto(saved));
    // Invalidate user list caches since user data changed
    cacheService.invalidateUserListCaches();
    
    return updatedUser;
  }

  @Override
  @Transactional
  public boolean deleteUser(final String userId) {
    if (userId == null) {
      throw new IllegalArgumentException("userId cannot be null");
    }
    
    // Get auth context from interceptor
    final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
    if (auth == null) {
      throw new IllegalArgumentException("Missing/invalid token");
    }
    
    // Authorization: only same user or admin/super_admin can delete
    final boolean allowed = "ADMIN".equals(auth.getRole()) || "SUPER_ADMIN".equals(auth.getRole());
    if (!allowed && !userId.equals(auth.getUserId())) {
      throw new IllegalArgumentException("Forbidden");
    }

    final UserEntity user = userRepository.findByUserIdAndStatusTrue(userId)
        .orElseThrow(
            () -> new NotFoundException("User not found or has been deleted with userId: " + userId)
        );
    user.setStatus(Boolean.FALSE); // mark as deleted
    userRepository.save(user);
    
    // Invalidate all caches related to this user
    cacheService.invalidateAllCachesForUser(userId);
    
    return true;
  }

  @Override
  @Transactional(readOnly = true)
  public Page<User> listUsers(int page, int pageSize, String roleFilter) {
    if (page < 0) {
      throw new IllegalArgumentException("Page number cannot be negative");
    }
    if (pageSize <= 0) {
      throw new IllegalArgumentException("Page size must be positive");
    }

    final String cacheKey = buildUserListCacheKey(page, pageSize, roleFilter);
    
    // Try to get from cache first
    Page<User> cachedUsers = cacheService.getCachedUserList(cacheKey, page, pageSize, roleFilter);
    if (cachedUsers != null) {
      logger.debug("Cache hit for user list with key: {}", cacheKey);
      return cachedUsers;
    }

    logger.debug("Cache miss for user list with key: {}, fetching from database", cacheKey);

    final org.springframework.data.domain.PageRequest pageable = org.springframework.data.domain.PageRequest.of(page, pageSize);
    final org.springframework.data.domain.Page<UserEntity> pageEntities;
    
    if (roleFilter != null && !roleFilter.isEmpty()) {
      pageEntities = userRepository.findByRoleAndStatusTrue(roleFilter, pageable);
    } else {
      pageEntities = userRepository.findByStatusTrue(pageable);
    }

    final java.util.List<User> result = new java.util.ArrayList<>();
    for (final UserEntity e : pageEntities.getContent()) {
      result.add(mapper.toProto(e));
    }
    
    final Page<User> userPage = new org.springframework.data.domain.PageImpl<>(result, pageable, pageEntities.getTotalElements());
    
    // Cache the entity page for future requests (not the proto page) to avoid serialization issues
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
  public Address addAddressToUser(final String userId, final Address address) {
    if (userId == null) {
      throw new IllegalArgumentException("userId cannot be null");
    }
    
    // Get auth context from interceptor
    final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
    if (auth == null) {
      throw new IllegalArgumentException("Missing/invalid token");
    }
    
    // Authorization: only same user or admin/super_admin can add addresses
    final boolean allowed = "ADMIN".equals(auth.getRole()) || "SUPER_ADMIN".equals(auth.getRole());
    if (!allowed && !userId.equals(auth.getUserId())) {
      throw new IllegalArgumentException("Forbidden");
    }

    final UserEntity user = userRepository.findByUserIdAndStatusTrue(userId)
        .orElseThrow(
            () -> new NotFoundException("User not found or has been deleted with userId: " + userId)
        );
    final AddressEntity entity = mapper.toEntity(address);
    entity.setUser(user);
    final AddressEntity saved = addressRepository.save(entity);
    final Address savedAddress = mapper.toProtoSafe(saved);
    
    // Update user cache with base user data (without addresses) to avoid serialization issues
    cacheService.cacheUser(userId, mapper.toProto(user));
    
    // Invalidate address list caches for this user
    cacheService.invalidateAddressListCachesForUser(userId);
    
    return savedAddress;
  }

  @Override
  @Transactional(readOnly = true)
  public java.util.List<Address> listAddressesByUser(final String userId) {
    if (userId == null) {
      throw new IllegalArgumentException("userId cannot be null");
    }
    
    // Get auth context from interceptor
    final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
    if (auth == null) {
      throw new IllegalArgumentException("Missing/invalid token");
    }
    
    // Authorization: only same user or admin/super_admin can list addresses
    final boolean allowed = "ADMIN".equals(auth.getRole()) || "SUPER_ADMIN".equals(auth.getRole());
    if (!allowed && !userId.equals(auth.getUserId())) {
      throw new IllegalArgumentException("Forbidden");
    }

    // Try to get from cache first
    String cacheKey = buildAddressListCacheKey(userId);
    java.util.List<Address> cachedAddresses = cacheService.getCachedAddressList(cacheKey);
    if (cachedAddresses != null) {
      logger.debug("Cache hit for address list with key: {}", cacheKey);
      return cachedAddresses;
    }

    logger.debug("Cache miss for address list with key: {}, fetching from database", cacheKey);

    final UserEntity user = userRepository.findByUserIdAndStatusTrue(userId)
        .orElseThrow(
            () -> new NotFoundException("User not found or has been deleted with userId: " + userId)
        );
    final java.util.List<AddressEntity> entities = addressRepository.findByUserAndStatusTrue(user);
    final java.util.List<Address> result = new java.util.ArrayList<>();
    for (final AddressEntity e : entities) {
      result.add(mapper.toProtoSafe(e));
    }
    
    // Cache the result for future requests
    cacheService.cacheAddressList(cacheKey, result);
    
    return result;
  }

  /**
   * Build cache key for address list based on user
   */
  private String buildAddressListCacheKey(String userId) {
    return "user:" + userId + ":addresses";
  }

  @Override
  @Transactional(readOnly = true)
  public LoginResponse login(final LoginRequest request) {
    LoginRequestValidator.validate(request);
    final UserEntity user = userRepository.findByEmailHash(com.nuclei.user.util.HashUtil.sha256Hex(request.getEmail()))
        .orElseThrow(() -> new NotFoundException("Invalid credentials"));
    if (!PasswordHashUtil.matches(request.getPassword(), user.getPasswordHash())) {
      throw new NotFoundException("Invalid credentials");
    }
    
    // Cache the base user (without addresses) after successful login to avoid serialization issues
    cacheService.cacheUser(user.getUserId(), mapper.toProto(user));
    
    final String token = JwtUtil.generateToken(user.getEmail(), user.getRole(), user.getUserId());
    return LoginResponse.newBuilder()
        .setAccessToken(token)
        .setUserId(user.getUserId())
        .build();
  }

  private User enrichWithAddresses(final User userProto, final UserEntity entity) {
    final java.util.List<AddressEntity> addrEntities = addressRepository.findByUserAndStatusTrue(entity);
    if (addrEntities == null || addrEntities.isEmpty()) {
      return userProto;
    }
    final User.Builder builder = userProto.toBuilder();
    for (final AddressEntity ae : addrEntities) {
      builder.addAddresses(mapper.toProtoSafe(ae));
    }
    return builder.build();
  }
}
