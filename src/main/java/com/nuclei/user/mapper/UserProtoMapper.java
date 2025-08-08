package com.nuclei.user.mapper;

import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.v1.messages.User;
import com.nuclei.user.v1.messages.Gender;
import com.nuclei.user.v1.messages.UserRole;
import org.mapstruct.*;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface UserProtoMapper {

  UserProtoMapper INSTANCE = Mappers.getMapper(UserProtoMapper.class);

  /**
   * Map proto User -> UserEntity.
   * - id ignored (DB-generated)
   * - createdAt/updatedAt ignored on input (managed server-side)
   * - enums -> stored as String (enum.name())
   */
  @Mapping(target = "id", ignore = true)
  @Mapping(source = "fullName", target = "fullName")
  @Mapping(source = "email", target = "email")
  @Mapping(source = "phone", target = "phone")
  @Mapping(source = "gender", target = "gender", qualifiedByName = "genderEnumToString")
  @Mapping(source = "role", target = "role", qualifiedByName = "roleEnumToString")
  @Mapping(target = "createdAt", ignore = true)
  @Mapping(target = "updatedAt", ignore = true)
  UserEntity toEntity(User proto);

  /**
   * Map UserEntity -> proto User
   * - id converted to String
   * - enum Strings -> proto enums (fallback to DUMMY_*)
   */
  @Mapping(target = "id", expression = "java(entity.getId() == null ? \"\" : String.valueOf(entity.getId()))")
  @Mapping(source = "fullName", target = "fullName")
  @Mapping(source = "email", target = "email")
  @Mapping(source = "phone", target = "phone")
  @Mapping(source = "gender", target = "gender", qualifiedByName = "stringToGenderEnum")
  @Mapping(source = "role", target = "role", qualifiedByName = "stringToRoleEnum")
  User toProto(UserEntity entity);

  // -----------------------
  // helpers for enum/string
  // -----------------------

  @Named("genderEnumToString")
  default String genderEnumToString(Gender gender) {
    return gender != null ? gender.name() : null;
  }

  @Named("roleEnumToString")
  default String roleEnumToString(UserRole role) {
    return role != null ? role.name() : null;
  }

  @Named("stringToGenderEnum")
  default Gender stringToGenderEnum(String gender) {
    if (gender == null) return Gender.DUMMY_GENDER;
    try {
      return Gender.valueOf(gender);
    } catch (IllegalArgumentException ex) {
      return Gender.DUMMY_GENDER;
    }
  }

  @Named("stringToRoleEnum")
  default UserRole stringToRoleEnum(String role) {
    if (role == null) return UserRole.DUMMY_USER_ROLE;
    try {
      return UserRole.valueOf(role);
    } catch (IllegalArgumentException ex) {
      return UserRole.DUMMY_USER_ROLE;
    }
  }
}
