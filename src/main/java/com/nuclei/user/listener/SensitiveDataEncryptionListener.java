package com.nuclei.user.listener;

import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.util.AesEncryptor;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;

public class SensitiveDataEncryptionListener {

  @PrePersist
  @PreUpdate
  public void handleEncryption(final Object entity) {
    if (entity instanceof UserEntity) {
      final UserEntity user = (UserEntity) entity;
      if (user.getPhone() != null) {
        user.setPhone(AesEncryptor.encrypt(user.getPhone()));
      }
    }
  }
}


