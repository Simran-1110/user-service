package com.nuclei.user.listener;

import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.util.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;

/**
 * Entity listener for UserEntity to handle all sensitive data operations
 * Automatically generates email hash and handles encryption before persist/update operations
 */
@Slf4j
public class UserEntityListener {

  @PrePersist
  @PreUpdate
  public void handleEncryption(final Object entity) {
    if (entity instanceof UserEntity) {
      final UserEntity user = (UserEntity) entity;
      
      // Generate email hash if email is present
      if (user.getEmail() != null) {
        String emailHash = SecurityUtils.sha256Hex(user.getEmail());
        user.setEmailHash(emailHash);
        log.debug("Generated email hash for user with ID: {}", user.getUserId());
      }
    }
  }
}
