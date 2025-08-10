package com.nuclei.user.repository;

import com.nuclei.user.entity.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JpaUserRepository extends JpaRepository<UserEntity, Long> {

  Optional<UserEntity> findByEmail(String email);
  Page<UserEntity> findByRole(String role, Pageable pageable);
  Page<UserEntity> findByStatusTrue(Pageable pageable);
  Optional<UserEntity> findByIdAndStatusTrue(Long id);

}
