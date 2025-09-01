package com.nuclei.user.dao;

import com.nuclei.user.entity.UserEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;


/**
 * Data Access Object for User operations
 * Handles all database interactions for User entity
 */
public interface IUserDao {

    /**
     * Save a user entity
     */
    UserEntity save(UserEntity user);

    /**
     * Find user by userId
     */
    Optional<UserEntity> findByUserId(String userId);

    /**
     * Find user by userId and status
     */
    Optional<UserEntity> findByUserIdAndStatusTrue(String userId);

    /**
     * Find user by email hash
     */
    Optional<UserEntity> findByEmailHash(String emailHash);

    /**
     * Find user by email hash and status
     */
    Optional<UserEntity> findByEmailHashAndStatusTrue(String emailHash);

    /**
     * Find all users with pagination
     */
    Page<UserEntity> findAll(Pageable pageable);

    /**
     * Find users by role and status with pagination
     */
    Page<UserEntity> findByRoleAndStatusTrue(String role, Pageable pageable);

    /**
     * Find users by status with pagination
     */
    Page<UserEntity> findByStatusTrue(Pageable pageable);

    /**
     * Generate unique userId
     */
    String generateUserId();
}
