package com.nuclei.user.listener;

import com.nuclei.user.entity.UserEntity;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;

public class SensitiveDataEncryptionListener {

  @PrePersist
  @PreUpdate
  public void handleEncryption(final Object entity) {
    if (entity instanceof UserEntity) {
      final UserEntity user = (UserEntity) entity;
      if (user.getEmail() != null) {
        user.setEmailHash(com.nuclei.user.util.HashUtil.sha256Hex(user.getEmail()));
      }
    }
  }
}


