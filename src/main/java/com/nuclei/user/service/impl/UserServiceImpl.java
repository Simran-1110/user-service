package com.nuclei.user.service.impl;

import static com.nuclei.user.util.IdUtil.parseId;

import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.entity.AddressEntity;
import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.mapper.UserProtoMapper;
import com.nuclei.user.repository.JpaUserRepository;
import com.nuclei.user.repository.JpaAddressRepository;
import com.nuclei.user.service.IUserService;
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


@Service
public class UserServiceImpl implements IUserService {

  private final JpaUserRepository userRepository;
  private final JpaAddressRepository addressRepository;
  private final UserProtoMapper mapper;

  public UserServiceImpl(
      final JpaUserRepository userRepository,
      final JpaAddressRepository addressRepository,
      final UserProtoMapper mapper
  ) {
    this.userRepository = userRepository;
    this.addressRepository = addressRepository;
    this.mapper = mapper;
  }

  @Override
  @Transactional
  public User createUser(final CreateUserRequest request) {

    CreateUserValidator.validate(request);
    // Ensure unique email
    final String email = request.getEmail();
    userRepository.findByEmail(email)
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
    return enrichWithAddresses(mapper.toProto(saved), saved);
  }


  @Override
  @Transactional(readOnly = true)
  public User getUserById(final String id) {
    final Long pk = parseId(id);
    final UserEntity entity = userRepository.findByIdAndStatusTrue(pk)
        .orElseThrow(
            () -> new NotFoundException("User not found or has been deleted with id: " + id)
        );
    return enrichWithAddresses(mapper.toProto(entity), entity);
  }

  @Override
  @Transactional
  public User updateUser(final UpdateUserRequest request) {

    UpdateUserValidator.validate(request);
    final Long pk = parseId(request.getId());
    final UserEntity existing = userRepository.findById(pk)
        .orElseThrow(() -> new NotFoundException("User not found with id: " + request.getId()));

    // Update only fields from proto
    if (request.hasFullName()) existing.setFullName(request.getFullName());
    if (request.hasEmail()) existing.setEmail(request.getEmail());
    if (request.hasPhone()) existing.setPhone(request.getPhone());
    if (request.hasGender()) existing.setGender(request.getGender().name());
    if (request.hasRole()) existing.setRole(request.getRole().name());
    if (request.hasPassword()) {
      existing.setPasswordHash(PasswordHashUtil.hashPassword(request.getPassword()));
    }

    final UserEntity saved = userRepository.save(existing);
    return enrichWithAddresses(mapper.toProto(saved), saved);
  }

  @Override
  @Transactional
  public boolean deleteUser(final String id) {
    final Long pk = parseId(id);
    final UserEntity user = userRepository.findById(pk)
        .orElseThrow(() -> new NotFoundException("User not found with id " + id));

    user.setStatus(Boolean.FALSE); // mark as deleted
    userRepository.save(user);
    return true;
  }

  @Override
  @Transactional(readOnly = true)
  public Page<User> listUsers(final int page, final int pageSize, final String roleFilter, final String accessToken) {
    if (!JwtUtil.isAdminOrSuperAdmin(accessToken)) {
      throw new IllegalArgumentException("Forbidden");
    }
    final Pageable pageable = org.springframework.data.domain.PageRequest.of(Math.max(page, 1) - 1, pageSize > 0 ? pageSize : Integer.MAX_VALUE);
    Page<UserEntity> pageRes;
    if (roleFilter == null || roleFilter.isEmpty()) {
      pageRes = userRepository.findByStatusTrue(pageable);
    } else {
      pageRes = userRepository.findByRoleAndStatusTrue(roleFilter, pageable);
    }
    return pageRes.map(entity -> enrichWithAddresses(mapper.toProto(entity), entity));
  }

  @Override
  @Transactional
  public Address addAddressToUser(final String userId, final Address address) {
    final Long pk = parseId(userId);
    final UserEntity user = userRepository.findById(pk)
        .orElseThrow(() -> new NotFoundException("User not found with id: " + userId));
    final AddressEntity entity = mapper.toEntity(address);
    entity.setUser(user);
    final AddressEntity saved = addressRepository.save(entity);
    return mapper.toProto(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public java.util.List<Address> listAddressesByUser(final String userId) {
    final Long pk = parseId(userId);
    final UserEntity user = userRepository.findById(pk)
        .orElseThrow(() -> new NotFoundException("User not found with id: " + userId));
    final java.util.List<AddressEntity> entities = addressRepository.findByUserAndStatusTrue(user);
    final java.util.List<Address> result = new java.util.ArrayList<>();
    for (AddressEntity e : entities) {
      result.add(mapper.toProto(e));
    }
    return result;
  }

  @Override
  @Transactional(readOnly = true)
  public LoginResponse login(final LoginRequest request) {
    LoginRequestValidator.validate(request);
    final UserEntity user = userRepository.findByEmail(request.getEmail())
        .orElseThrow(() -> new NotFoundException("Invalid credentials"));
    if (!PasswordHashUtil.matches(request.getPassword(), user.getPasswordHash())) {
      throw new NotFoundException("Invalid credentials");
    }
    final String token = JwtUtil.generateToken(user.getEmail(), user.getRole());
    return LoginResponse.newBuilder().setAccessToken(token).build();
  }

  private User enrichWithAddresses(final User userProto, final UserEntity entity) {
    final java.util.List<AddressEntity> addrEntities = addressRepository.findByUserAndStatusTrue(entity);
    if (addrEntities == null || addrEntities.isEmpty()) {
      return userProto;
    }
    final User.Builder builder = userProto.toBuilder();
    for (AddressEntity ae : addrEntities) {
      builder.addAddresses(mapper.toProto(ae));
    }
    return builder.build();
  }
}
