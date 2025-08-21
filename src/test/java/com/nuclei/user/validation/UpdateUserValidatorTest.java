package com.nuclei.user.validation;

import com.nuclei.user.v1.messages.UpdateUserRequest;
import com.nuclei.user.v1.messages.Gender;
import com.nuclei.user.v1.messages.UserRole;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UpdateUserValidatorTest {

  @Test
  void validate_ValidRequest_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setFullName("John Doe Updated")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmptyPassword_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setPassword("")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_WeakPassword_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setPassword("weak")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_PasswordTooShort_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setPassword("Abc1!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }


  @Test
  void validate_PasswordWithoutNumber_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setPassword("Secret!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_ValidPasswordWithAllRequirements_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_ValidPasswordWithComplexCharacters_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setPassword("S3cr3t@#$%")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_ValidPhoneNumber_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setPhone("+1-234-567-8900")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_PhoneNumberWithSpaces_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setPhone("+1 234 567 8900")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_PhoneNumberWithParentheses_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setPhone("(234) 567-8900")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_ValidGender_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setGender(Gender.FEMALE)
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_ValidRole_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setRole(UserRole.ADMIN)
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_AllFieldsProvided_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setFullName("John Doe Updated")
        .setEmail("john.updated@example.com")
        .setPhone("+1-234-567-8900")
        .setGender(Gender.FEMALE)
        .setRole(UserRole.ADMIN)
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_MinimalRequiredFields_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithSpecialCharacters_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setEmail("john+tag@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithSubdomain_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setEmail("john@sub.example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithNumbers_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setEmail("john123@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithHyphens_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setEmail("john-doe@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithUnderscores_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setEmail("john_doe@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithDots_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setEmail("john.doe@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithMultipleDots_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setEmail("john.doe@example.co.uk")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithUnicodeCharacters_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setEmail("john@exämple.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithVeryLongDomain_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setEmail("john@very.long.domain.name.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithVeryLongLocalPart_Success() {
    String longLocalPart = "very.long.local.part.that.exceeds.normal.length.limits";
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setEmail(longLocalPart + "@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailIdWithSpecialCharacters_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john+tag@example.com")
        .setFullName("John Doe Updated")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailIdWithSubdomain_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@sub.example.com")
        .setFullName("John Doe Updated")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailIdWithNumbers_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john123@example.com")
        .setFullName("John Doe Updated")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailIdWithHyphens_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john-doe@example.com")
        .setFullName("John Doe Updated")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailIdWithUnderscores_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john_doe@example.com")
        .setFullName("John Doe Updated")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailIdWithDots_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john.doe@example.com")
        .setFullName("John Doe Updated")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailIdWithMultipleDots_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john.doe@example.co.uk")
        .setFullName("John Doe Updated")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailIdWithUnicodeCharacters_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@exämple.com")
        .setFullName("John Doe Updated")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailIdWithVeryLongDomain_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@very.long.domain.name.com")
        .setFullName("John Doe Updated")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailIdWithVeryLongLocalPart_Success() {
    String longLocalPart = "very.long.local.part.that.exceeds.normal.length.limits";
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId(longLocalPart + "@example.com")
        .setFullName("John Doe Updated")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_OnlyEmailIdProvided_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_OnlyEmailIdAndFullNameProvided_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setFullName("John Doe Updated")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_OnlyEmailIdAndNewEmailProvided_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setEmail("john.updated@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_OnlyEmailIdAndPhoneProvided_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setPhone("+1-234-567-8900")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_OnlyEmailIdAndGenderProvided_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setGender(Gender.FEMALE)
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_OnlyEmailIdAndRoleProvided_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setRole(UserRole.ADMIN)
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_OnlyEmailIdAndPasswordProvided_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }
}
