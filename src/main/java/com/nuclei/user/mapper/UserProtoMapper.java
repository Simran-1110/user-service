package com.nuclei.user.mapper;

import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.entity.AddressEntity;
import com.nuclei.user.util.SecurityUtils;
import com.nuclei.user.v1.messages.Gender;
import com.nuclei.user.v1.messages.User;
import com.nuclei.user.v1.messages.UserRole;
import com.nuclei.user.v1.messages.Address;
import com.nuclei.user.v1.messages.CreateUserRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;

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
   * Map CreateUserRequest -> UserEntity.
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
  UserEntity toEntity(CreateUserRequest request);

  /**
   * Map proto Address -> AddressEntity.
   * - id ignored (DB-generated)
   * - user ignored (managed by service layer)
   * - inherited audit fields managed automatically by JPA
   */
  @Mapping(target = "id", ignore = true)
  @Mapping(target = "user", ignore = true)
  AddressEntity toEntity(Address address);

  /**
   * Map UserEntity -> proto User.
   * - userId mapped directly
   * - enum Strings -> proto enums (fallback to DUMMY_*)
   * - addresses mapped using custom method
   */
  @Mapping(source = "gender", target = "gender", qualifiedByName = "stringToGenderEnum")
  @Mapping(source = "role", target = "role", qualifiedByName = "stringToRoleEnum")
  @Mapping(source = "phone", target = "phone", qualifiedByName = "decryptStringSafe")
  @Mapping(source = "email", target = "email", qualifiedByName = "decryptStringSafe")
  @Mapping(source = "addresses", target = "addressesList", qualifiedByName = "addressesToProto")
  User toProto(UserEntity entity);

  // Address toProto with decryption for protected fields - using custom method for null safety
  default Address toProto(AddressEntity entity) {
    if (entity == null) {
      return null;
    }
    
    Address.Builder builder = Address.newBuilder();
    
    // Only set fields that are not null and not empty
    if (entity.getStreetLine1() != null && !entity.getStreetLine1().trim().isEmpty()) {
      builder.setStreetLine1(decryptStringSafe(entity.getStreetLine1()));
    }
    if (entity.getStreetLine2() != null && !entity.getStreetLine2().trim().isEmpty()) {
      builder.setStreetLine2(decryptStringSafe(entity.getStreetLine2()));
    }
    if (entity.getCity() != null && !entity.getCity().trim().isEmpty()) {
      builder.setCity(entity.getCity());
    }
    if (entity.getState() != null && !entity.getState().trim().isEmpty()) {
      builder.setState(entity.getState());
    }
    if (entity.getPostalCode() != null && !entity.getPostalCode().trim().isEmpty()) {
      builder.setPostalCode(decryptStringSafe(entity.getPostalCode()));
    }
    if (entity.getCountry() != null && !entity.getCountry().trim().isEmpty()) {
      builder.setCountry(entity.getCountry());
    }
    
    return builder.build();
  }

  // Helper method to convert List<AddressEntity> to List<Address>
  @Named("addressesToProto")
  default List<Address> addressesToProto(List<AddressEntity> addresses) {
    if (addresses == null || addresses.isEmpty()) {
      return new ArrayList<>();
    }
    
    return addresses.stream()
        .map(this::toProto)
        .filter(address -> address != null)
        .collect(Collectors.toList());
  }

  // Custom mapping method for User to avoid collection modification issues
  @Named("userToProtoWithAddresses")
  default User userToProtoWithAddresses(UserEntity entity) {
    if (entity == null) {
      return null;
    }
    
    User.Builder user = User.newBuilder();
    
    // Set basic fields with null safety
    if (entity.getGender() != null) {
      user.setGender(stringToGenderEnum(entity.getGender()));
    }
    if (entity.getRole() != null) {
      user.setRole(stringToRoleEnum(entity.getRole()));
    }
    if (entity.getPhone() != null) {
      user.setPhone(decryptStringSafe(entity.getPhone()));
    }
    if (entity.getEmail() != null) {
      user.setEmail(decryptStringSafe(entity.getEmail()));
    }
    if (entity.getUserId() != null) {
      user.setUserId(entity.getUserId());
    }
    if (entity.getFullName() != null) {
      user.setFullName(entity.getFullName());
    }
    
    // Handle addresses safely
    List<Address> addresses = addressesToProto(entity.getAddresses());
    if (addresses != null && !addresses.isEmpty()) {
      user.addAllAddresses(addresses);
    }
    
    return user.build();
  }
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
    if (gender == null || gender.trim().isEmpty()) {
      return Gender.DUMMY_GENDER;
    }
    try {
      return Gender.valueOf(gender.toUpperCase());
    } catch (IllegalArgumentException e) {
      return Gender.DUMMY_GENDER;
    }
  }

  @Named("stringToRoleEnum")
  default UserRole stringToRoleEnum(String role) {
    if (role == null || role.trim().isEmpty()) {
      return UserRole.DUMMY_USER_ROLE;
    }
    try {
      return UserRole.valueOf(role.toUpperCase());
    } catch (IllegalArgumentException e) {
      return UserRole.DUMMY_USER_ROLE;
    }
  }

  // -----------------------
  // helpers for encryption/decryption
  // -----------------------

  @Named("decryptStringSafe")
  default String decryptStringSafe(String encrypted) {
    if (encrypted == null) {
      return null;
    }
    try {
      return SecurityUtils.decryptAes(encrypted);
    } catch (Exception e) {
      return encrypted; // return as-is if decryption fails
    }
  }
}
