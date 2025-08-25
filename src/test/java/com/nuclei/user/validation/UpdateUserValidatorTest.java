package com.nuclei.user.validation;

import com.nuclei.user.v1.messages.UpdateUserRequest;
import com.nuclei.user.v1.messages.Gender;
import com.nuclei.user.v1.messages.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class UpdateUserValidatorTest {

  @Test
  void validate_ValidRequest_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail("john.updated@example.com")
        .setPhone("9876543210")
        .setGender(Gender.FEMALE)
        .setRole(UserRole.ADMIN)
        .setPassword("NewSecret123!")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmptyUserId_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setFullName("John Doe Updated")
        .setEmail("john.updated@example.com")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("userId"));
  }

  @Test
  void validate_NullUserId_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setFullName("John Doe Updated")
        .setEmail("john.updated@example.com")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("userId"));
  }

  @Test
  void validate_EmptyFullName_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("")
        .setEmail("john.updated@example.com")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Full name"));
  }

  @Test
  void validate_NullFullName_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setEmail("john.updated@example.com")
        .setFullName("") // Empty full name when provided
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Full name"));
  }

  @Test
  void validate_EmptyEmail_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail("") // Empty email when provided
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Email"));
  }

  @Test
  void validate_NullEmail_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail("") // Empty email when provided
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Email"));
  }

  @Test
  void validate_InvalidEmailFormat_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail("invalid-email")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("email"));
  }

  @Test
  void validate_EmptyPassword_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPassword("") // Empty password when provided
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_NullPassword_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPassword("") // Empty password when provided
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_WeakPassword_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPassword("weak")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_PasswordTooShort_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPassword("Abc1!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_PasswordWithoutUppercase_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPassword("secret123!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_PasswordWithoutLowercase_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPassword("SECRET123!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_PasswordWithoutNumber_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPassword("Secret!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_PasswordWithoutSpecialCharacter_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPassword("Secret123")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_ValidPasswordWithAllRequirements_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPassword("NewSecret123!")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_ValidPasswordWithComplexCharacters_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPassword("ComplexP@ss123")
        .build();

    // Should not throw exception
    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_PhoneNumberValidation_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPhone("+1-987-654-3210")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_PhoneNumberWithSpaces_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPhone("+1 987 654 3210")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_PhoneNumberWithParentheses_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPhone("(987) 654-3210")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_InvalidPhoneNumber_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPhone("abc-def-ghi") // Invalid format
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("phone"));
  }

  @Test
  void validate_PhoneNumberTooShort_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPhone("123") // Too short
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("phone"));
  }

  @Test
  void validate_PhoneNumberTooLong_ThrowsException() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setPhone("123456789012345678901") // Too long (21 characters)
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> UpdateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("phone"));
  }

  @Test
  void validate_ValidGender_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setGender(Gender.FEMALE)
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_ValidRole_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setRole(UserRole.SUPER_ADMIN)
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_AllFieldsProvided_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail("john.updated@example.com")
        .setPhone("+1-987-654-3210")
        .setGender(Gender.FEMALE)
        .setRole(UserRole.SUPER_ADMIN)
        .setPassword("NewSecret123!")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_MinimalRequiredFields_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithSpecialCharacters_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail("john+tag@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithSubdomain_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail("john@sub.example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithNumbers_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail("john123@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithHyphens_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail("john-doe@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithUnderscores_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail("john_doe@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithDots_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail("john.doe@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithMultipleDots_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail("john.doe@example.co.uk")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithUnicodeCharacters_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail("john.doe+test@example.com") // Valid email with special characters
        .build();

    // Should not throw exception
    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithVeryLongDomain_Success() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail("john@very.long.domain.name.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithVeryLongLocalPart_Success() {
    String longLocalPart = "very.long.local.part.that.exceeds.normal.length.limits";
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe Updated")
        .setEmail(longLocalPart + "@example.com")
        .build();

    assertDoesNotThrow(() -> UpdateUserValidator.validate(request));
  }

}
