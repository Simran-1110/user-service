package com.nuclei.user.repository;

import com.nuclei.user.entity.UserEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;


public interface JpaUserRepository extends JpaRepository<UserEntity, Long> {

  Optional<UserEntity> findByEmail(String email);

  Page<UserEntity> findByRoleAndStatusTrue(String role, Pageable pageable);

  Page<UserEntity> findByStatusTrue(Pageable pageable);

  Optional<UserEntity> findByIdAndStatusTrue(Long id);

}
