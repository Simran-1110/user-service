package com.nuclei.user.service.impl;

import static com.nuclei.user.util.IdUtil.parseId;

import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.mapper.UserProtoMapper;
import com.nuclei.user.repository.JpaUserRepository;
import com.nuclei.user.service.IUserService;
import com.nuclei.user.v1.messages.User;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@RequiredArgsConstructor
public class UserServiceImpl implements IUserService {

  private final JpaUserRepository userRepository;
  private final UserProtoMapper mapper;


  @Override
  @Transactional
  public User createUser(final User userProto) {
    // Ensure unique email
    final String email = userProto.getEmail();
    userRepository.findByEmail(email)
        .ifPresent(existing -> {
          throw new IllegalArgumentException("Email already exists: " + email);
        });

    // Map to entity
    final UserEntity entity = mapper.toEntity(userProto);
    entity.setCreatedAt(Instant.now());

    final UserEntity saved = userRepository.save(entity);
    return mapper.toProto(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public User getUserById(final String id) {
    final Long pk = parseId(id);
    final UserEntity entity = userRepository.findByIdAndStatusTrue(pk)
        .orElseThrow(
            () -> new NotFoundException("User not found or has been deleted with id: " + id)
        );
    return mapper.toProto(entity);
  }

  @Override
  @Transactional
  public User updateUser(final String id, final User userProto) {
    final Long pk = parseId(id);
    final UserEntity existing = userRepository.findById(pk)
        .orElseThrow(() -> new NotFoundException("User not found with id: " + id));

    // Update only fields from proto
    existing.setFullName(userProto.getFullName());
    existing.setEmail(userProto.getEmail());
    existing.setPhone(userProto.getPhone());
    existing.setGender(userProto.getGender().name());
    existing.setRole(userProto.getRole().name());
    existing.setUpdatedAt(Instant.now());

    final UserEntity saved = userRepository.save(existing);
    return mapper.toProto(saved);
  }

  @Override
  @Transactional
  public boolean deleteUser(final String id) {
    final Long pk = parseId(id);
    final UserEntity user = userRepository.findById(pk)
        .orElseThrow(() -> new NotFoundException("User not found with id " + id));

    user.setStatus(false); // mark as deleted
    userRepository.save(user);
    return true;
  }

  @Override
  @Transactional(readOnly = true)
  public Page<User> listUsers(final String roleFilter, final Pageable pageable) {
    Page<UserEntity> page;
    if (roleFilter == null || roleFilter.isEmpty()) {
      page = userRepository.findByStatusTrue(pageable);
    } else {
      page = userRepository.findByRole(roleFilter, pageable);
    }
    return page.map(mapper::toProto);
  }
}
