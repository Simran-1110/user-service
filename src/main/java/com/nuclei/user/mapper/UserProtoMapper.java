package com.nuclei.user.mapper;

import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.entity.AddressEntity;
import com.nuclei.user.v1.messages.Gender;
import com.nuclei.user.v1.messages.User;
import com.nuclei.user.v1.messages.UserRole;
import com.nuclei.user.v1.messages.Address;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;


@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserProtoMapper {

  /**
   * Map proto User -> UserEntity.
   * - id ignored (DB-generated)
   * - userId ignored (auto-generated)
   * - createdAt/updatedAt ignored on input (managed server-side)
   * - enums -> stored as String (enum.name())
   */
  @Mapping(target = "id", ignore = true)
  @Mapping(source = "gender", target = "gender", qualifiedByName = "genderEnumToString")
  @Mapping(target = "userId", ignore = true)
  @Mapping(source = "role", target = "role", qualifiedByName = "roleEnumToString")
  @Mapping(target = "addresses", ignore = true)
  UserEntity toEntity(User proto);

  /**
   * Map UserEntity -> proto User.
   * - userId mapped directly
   * - enum Strings -> proto enums (fallback to DUMMY_*)
   */
  @Mapping(source = "userId", target = "userId")
  @Mapping(source = "gender", target = "gender", qualifiedByName = "stringToGenderEnum")
  @Mapping(source = "role", target = "role", qualifiedByName = "stringToRoleEnum")
  @Mapping(source = "phone", target = "phone", qualifiedByName = "decryptStringSafe")
  @Mapping(source = "email", target = "email", qualifiedByName = "decryptStringSafe")
  @Mapping(target = "addressesList", ignore = true)
  User toProto(UserEntity entity);

  // Address mappings with decryption for protected fields - using custom safe method instead
  // @Mapping(source = "streetLine1", target = "streetLine1", qualifiedByName = "decryptStringSafe")
  // @Mapping(source = "streetLine2", target = "streetLine2", qualifiedByName = "decryptStringSafe")
  // @Mapping(source = "postalCode", target = "postalCode", qualifiedByName = "decryptStringSafe")
  // Address toProto(AddressEntity entity);

  // Delegate to safe method to avoid null pointer issues
  default Address toProto(AddressEntity entity) {
    return toProtoSafe(entity);
  }

  // Custom method to handle Address toProto with null safety
  default Address toProtoSafe(AddressEntity entity) {
    if (entity == null) {
      return null;
    }
    
    Address.Builder builder = Address.newBuilder();
    
    if (entity.getStreetLine1() != null) {
      builder.setStreetLine1(decryptStringSafe(entity.getStreetLine1()));
    }
    if (entity.getStreetLine2() != null) {
      builder.setStreetLine2(decryptStringSafe(entity.getStreetLine2()));
    }
    if (entity.getCity() != null) {
      builder.setCity(entity.getCity());
    }
    if (entity.getState() != null) {
      builder.setState(entity.getState());
    }
    if (entity.getPostalCode() != null) {
      builder.setPostalCode(decryptStringSafe(entity.getPostalCode()));
    }
    if (entity.getCountry() != null) {
      builder.setCountry(entity.getCountry());
    }
    
    return builder.build();
  }

  // For entity, fields will be encrypted by listener on persist/update
  AddressEntity toEntity(Address address);

  // -----------------------
  // helpers for enum/string
  // -----------------------

  @Named("genderEnumToString")
  default String genderEnumToString(Gender gender) {
    return gender == null ? null : gender.name();
  }

  @Named("roleEnumToString")
  default String roleEnumToString(UserRole role) {
    return role == null ? null : role.name();
  }

  @Named("stringToGenderEnum")
  default Gender stringToGenderEnum(String gender) {
    if (gender == null) {
      return Gender.DUMMY_GENDER;
    }
    try {
      return Gender.valueOf(gender);
    } catch (IllegalArgumentException ex) {
      return Gender.DUMMY_GENDER;
    }
  }

  @Named("stringToRoleEnum")
  default UserRole stringToRoleEnum(String role) {
    if (role == null) {
      return UserRole.DUMMY_USER_ROLE;
    }
    try {
      return UserRole.valueOf(role);
    } catch (IllegalArgumentException ex) {
      return UserRole.DUMMY_USER_ROLE;
    }
  }

  @Named("decryptStringSafe")
  default String decryptStringSafe(String encrypted) {
    if (encrypted == null) {
      return null;
    }
    try {
      return com.nuclei.user.util.AesEncryptor.decrypt(encrypted);
    } catch (Exception ex) {
      return encrypted;
    }
  }
}
