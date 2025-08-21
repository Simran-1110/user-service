package com.nuclei.user.util;

import javax.persistence.AttributeConverter;
import javax.persistence.Converter;

@Converter(autoApply = false)
public class AesStringAttributeConverter implements AttributeConverter<String, String> {

  @Override
  public String convertToDatabaseColumn(String attribute) {
    if (attribute == null || attribute.isEmpty()) {
      return attribute;
    }
    return AesEncryptor.encrypt(attribute);
  }

  @Override
  public String convertToEntityAttribute(String dbData) {
    if (dbData == null || dbData.isEmpty()) {
      return dbData;
    }
    try {
      return AesEncryptor.decrypt(dbData);
    } catch (Exception ex) {
      return dbData;
    }
  }
}


