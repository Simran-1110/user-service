package com.nuclei.user.service.impl;

import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.mapper.UserProtoMapper;
import com.nuclei.user.repository.JpaUserRepository;
import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.service.port.UserPort;
import com.nuclei.user.v1.messages.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserPort {

  private final JpaUserRepository userRepository;
  private final UserProtoMapper mapper;

  /**
   * Safely parse proto string ID to Long PK.
   */
  private Long parseId(String id) {
    try {
      return Long.parseLong(id);
    } catch (NumberFormatException ex) {
      throw new IllegalArgumentException("Invalid ID format: " + id, ex);
    }
  }

  @Override
  @Transactional
  public User createUser(User userProto) {
    // Ensure unique email
    String email = userProto.getEmail();
    userRepository.findByEmail(email)
        .ifPresent(existing -> {
          throw new IllegalArgumentException("Email already exists: " + email);
        });

    // Map to entity
    UserEntity entity = mapper.toEntity(userProto);
    entity.setCreatedAt(Instant.now());

    UserEntity saved = userRepository.save(entity);
    return mapper.toProto(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public User getUserById(String id) {
    Long pk = parseId(id);
    UserEntity entity = userRepository.findByIdAndStatusTrue(pk)
        .orElseThrow(() -> new NotFoundException("User not found or has been deleted with id: " + id));
    return mapper.toProto(entity);
  }

  @Override
  @Transactional
  public User updateUser(String id, User userProto) {
    Long pk = parseId(id);
    UserEntity existing = userRepository.findById(pk)
        .orElseThrow(() -> new NotFoundException("User not found with id: " + id));

    // Update only fields from proto
    existing.setFullName(userProto.getFullName());
    existing.setEmail(userProto.getEmail());
    existing.setPhone(userProto.getPhone());
    existing.setGender(userProto.getGender().name());
    existing.setRole(userProto.getRole().name());
    existing.setUpdatedAt(Instant.now());

    UserEntity saved = userRepository.save(existing);
    return mapper.toProto(saved);
  }

  @Override
  @Transactional
  public boolean deleteUser(String id) {
    Long pk = parseId(id);
    UserEntity user = userRepository.findById(pk)
        .orElseThrow(() -> new NotFoundException("User not found with id " + id));

    user.setStatus(false); // mark as deleted
    userRepository.save(user);
    return true;
  }

  @Override
  @Transactional(readOnly = true)
  public Page<User> listUsers(String roleFilter, Pageable pageable) {
    Page<UserEntity> page;
    if (roleFilter == null || roleFilter.isEmpty()) {
      page = userRepository.findByStatusTrue(pageable);
    } else {
      page = userRepository.findByRole(roleFilter, pageable);
    }
    return page.map(mapper::toProto);
  }
}
