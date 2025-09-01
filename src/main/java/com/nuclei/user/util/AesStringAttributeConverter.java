package com.nuclei.user.util;

import javax.persistence.AttributeConverter;
import javax.persistence.Converter;

@Converter(autoApply = false)
public class AesStringAttributeConverter implements AttributeConverter<String, String> {

  @Override
  public String convertToDatabaseColumn(final String attribute) {
    if (attribute == null || attribute.isEmpty()) {
      return attribute;
    }
    return SecurityUtils.encryptAes(attribute);
  }

  @Override
  public String convertToEntityAttribute(final String dbData) {
    if (dbData == null || dbData.isEmpty()) {
      return dbData;
    }
    try {
      return SecurityUtils.decryptAes(dbData);
    } catch (Exception ex) {
      return dbData;
    }
  }
}


