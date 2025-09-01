package com.nuclei.user.dao.impl;

import com.nuclei.user.dao.IUserDao;
import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Implementation of UserDao interface
 * Handles all database interactions for User entity
 */
@Slf4j
@Repository
public class UserDaoImpl implements IUserDao {

    private final UserRepository userRepository;

    public UserDaoImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserEntity save(UserEntity user) {
        log.debug("Saving user with userId: {}", user.getUserId());
        return userRepository.save(user);
    }

    @Override
    public Optional<UserEntity> findByUserId(String userId) {
        log.debug("Finding user by userId: {}", userId);
        return userRepository.findByUserId(userId);
    }

    @Override
    public Optional<UserEntity> findByUserIdAndStatusTrue(String userId) {
        log.debug("Finding active user by userId: {}", userId);
        return userRepository.findByUserIdAndStatusTrue(userId);
    }

    @Override
    public Optional<UserEntity> findByEmailHash(String emailHash) {
        log.debug("Finding user by email hash: {}", emailHash);
        return userRepository.findByEmailHash(emailHash);
    }

    @Override
    public Optional<UserEntity> findByEmailHashAndStatusTrue(String emailHash) {
        log.debug("Finding active user by email hash: {}", emailHash);
        return userRepository.findByEmailHashAndStatusTrue(emailHash);
    }

    @Override
    public Page<UserEntity> findAll(Pageable pageable) {
        log.debug("Finding all users with pagination: {}", pageable);
        return userRepository.findAll(pageable);
    }

    @Override
    public Page<UserEntity> findByRoleAndStatusTrue(String role, Pageable pageable) {
        log.debug("Finding active users by role: {} with pagination: {}", role, pageable);
        return userRepository.findByRoleAndStatusTrue(role, pageable);
    }

    @Override
    public Page<UserEntity> findByStatusTrue(Pageable pageable) {
        log.debug("Finding all active users with pagination: {}", pageable);
        return userRepository.findByStatusTrue(pageable);
    }

    @Override
    public String generateUserId() {
        String userId = UUID.randomUUID().toString().replace("-", "");
        log.debug("Generated new userId: {}", userId);
        return userId;
    }
}
