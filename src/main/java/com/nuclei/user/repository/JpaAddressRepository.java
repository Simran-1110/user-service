package com.nuclei.user.repository;

import com.nuclei.user.entity.AddressEntity;
import com.nuclei.user.entity.UserEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaAddressRepository extends JpaRepository<AddressEntity, Long> {

  List<AddressEntity> findByUserAndStatusTrue(UserEntity user);
}


