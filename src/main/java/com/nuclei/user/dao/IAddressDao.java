package com.nuclei.user.dao;

import com.nuclei.user.entity.AddressEntity;
import com.nuclei.user.entity.UserEntity;
import java.util.List;

public interface IAddressDao {

  AddressEntity save(AddressEntity address);

  List<AddressEntity> findByUserAndStatusTrue(UserEntity user);

  void deleteById(Long id);
}
