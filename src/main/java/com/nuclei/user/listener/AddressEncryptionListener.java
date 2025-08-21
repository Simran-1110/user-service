package com.nuclei.user.listener;

import com.nuclei.user.entity.AddressEntity;
import com.nuclei.user.util.AesEncryptor;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;

public class AddressEncryptionListener {

  @PrePersist
  @PreUpdate
  public void handleEncryption(final Object entity) {
    if (entity instanceof AddressEntity) {
      final AddressEntity addr = (AddressEntity) entity;
      if (addr.getStreetLine1() != null) {
        addr.setStreetLine1(AesEncryptor.encrypt(addr.getStreetLine1()));
      }
      if (addr.getStreetLine2() != null) {
        addr.setStreetLine2(AesEncryptor.encrypt(addr.getStreetLine2()));
      }
      if (addr.getPostalCode() != null) {
        addr.setPostalCode(AesEncryptor.encrypt(addr.getPostalCode()));
      }
    }
  }
}


