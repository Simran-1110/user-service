package com.nuclei.user.validation;

import com.nuclei.user.v1.messages.CreateUserRequest;
import com.nuclei.user.v1.messages.Gender;
import com.nuclei.user.v1.messages.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class CreateUserValidatorTest {

  @Test
  void validate_ValidRequest_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("1234567890")
        .setGender(Gender.MALE)
        .setRole(UserRole.USER)
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }

  @Test
  void validate_EmptyFullName_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("")
        .setEmail("john@example.com")
        .setPassword("Secret123!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Full name"));
  }

  @Test
  void validate_NullFullName_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret123!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Full name"));
  }

  @Test
  void validate_EmptyEmail_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("")
        .setPassword("Secret123!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("email"));
  }

  @Test
  void validate_NullEmail_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setPassword("Secret123!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("email"));
  }

  @Test
  void validate_InvalidEmailFormat_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("invalid-email")
        .setPassword("Secret123!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("email"));
  }

  @Test
  void validate_EmptyPassword_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("709468925098")
        .setPassword("")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertEquals(ex.getMessage(), "Password must be 8+ chars with upper, lower, digit, and special char");
  }

  @Test
  void validate_NullPassword_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("709468925098")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_WeakPassword_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("709468925098")
        .setPassword("weak")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_PasswordTooShort_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("709468925098")
        .setPassword("Abc1!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_PasswordWithoutUppercase_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("709468925098")
        .setPassword("secret123!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_PasswordWithoutLowercase_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("709468925098")
        .setPassword("SECRET123!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_PasswordWithoutNumber_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("709468925098")
        .setPassword("Secret!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_PasswordWithoutSpecialCharacter_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("709468925098")
        .setPassword("Secret123")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_ValidPasswordWithAllRequirements_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("709468925098")
        .setPassword("Secret123!")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }


  @Test
  void validate_PhoneNumberValidation_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("6135678900")
        .setPassword("Secret123!")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }


  @Test
  void validate_InvalidPhoneNumber_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("invalid-phone")
        .setPassword("Secret123!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Phone"));
  }

  @Test
  void validate_PhoneNumberTooShort_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("123")
        .setPassword("Secret123!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Phone"));
  }

  @Test
  void validate_PhoneNumberTooLong_ThrowsException() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("12345678901234567890")
        .setPassword("Secret123!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> CreateUserValidator.validate(request));
    assertTrue(ex.getMessage().contains("Phone"));
  }

  @Test
  void validate_ValidGender_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setGender(Gender.MALE)
        .setPassword("Secret123!")
        .setPhone("65906853568")
        .setRole(UserRole.ADMIN)
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }

  @Test
  void validate_ValidRole_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .setPassword("Secret123!")
        .setPhone("3409835273")
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }

  @Test
  void validate_AllFieldsProvided_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("52345678900")
        .setGender(Gender.MALE)
        .setRole(UserRole.USER)
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }

  @Test
  void validate_MinimalRequiredFields_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPassword("Secret123!")
        .setPhone("3490537623")
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithSpecialCharacters_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john+tag@example.com")
        .setPassword("Secret123!")
        .setPhone("347983476234")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithSubdomain_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@sub.example.com")
        .setPassword("Secret123!")
        .setPhone("347983476234")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithNumbers_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john123@example.com")
        .setPassword("Secret123!")
        .setPhone("347983476234")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithHyphens_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john-doe@example.com")
        .setPassword("Secret123!")
        .setPhone("347983476234")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithUnderscores_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john_doe@example.com")
        .setPassword("Secret123!")
        .setPhone("347983476234")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithDots_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john.doe@example.com")
        .setPassword("Secret123!")
        .setPhone("347983476234")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithMultipleDots_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john.doe@example.co.uk")
        .setPassword("Secret123!")
        .setPhone("347983476234")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }


  @Test
  void validate_EmailWithVeryLongDomain_Success() {
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@very.long.domain.name.com")
        .setPassword("Secret123!")
        .setPhone("347983476234")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }

  @Test
  void validate_EmailWithVeryLongLocalPart_Success() {
    String longLocalPart = "very.long.local.part.that.exceeds.normal.length.limits";
    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail(longLocalPart + "@example.com")
        .setPassword("Secret123!")
        .setPhone("347983476234")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .build();

    assertDoesNotThrow(() -> CreateUserValidator.validate(request));
  }
}
