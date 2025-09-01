package com.nuclei.user.validation;

import com.nuclei.user.v1.messages.LoginRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class LoginRequestValidatorTest {

  @Test
  void validate_ValidRequest_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_EmptyEmail_ThrowsException() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("")
        .setPassword("Secret123!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> LoginRequestValidator.validate(request));
    assertTrue(ex.getMessage().contains("Email"));
  }

  @Test
  void validate_NullEmail_ThrowsException() {
    LoginRequest request = LoginRequest.newBuilder()
        .setPassword("Secret123!")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> LoginRequestValidator.validate(request));
    assertTrue(ex.getMessage().contains("Email"));
  }

  @Test
  void validate_EmptyPassword_ThrowsException() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> LoginRequestValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_NullPassword_ThrowsException() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
        () -> LoginRequestValidator.validate(request));
    assertTrue(ex.getMessage().contains("Password"));
  }

  @Test
  void validate_EmailWithSpecialCharacters_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john+tag@example.com")
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_EmailWithSubdomain_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@sub.example.com")
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_EmailWithNumbers_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john123@example.com")
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_EmailWithHyphens_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john-doe@example.com")
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_EmailWithUnderscores_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john_doe@example.com")
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_EmailWithDots_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john.doe@example.com")
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_EmailWithMultipleDots_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john.doe@example.co.uk")
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_EmailWithUnicodeCharacters_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@exämple.com")
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_EmailWithVeryLongDomain_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@very.long.domain.name.com")
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_EmailWithVeryLongLocalPart_Success() {
    String longLocalPart = "very.long.local.part.that.exceeds.normal.length.limits";
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail(longLocalPart + "@example.com")
        .setPassword("Secret123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithSpecialCharacters_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret@#$%")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithUnicodeCharacters_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secretäöüß")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithEmojis_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret😀🎉")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithSpaces_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret 123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithTabs_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\t123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithNewlines_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\n123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithCarriageReturns_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\r123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithFormFeeds_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\f123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithBackspaces_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\b123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithVerticalTabs_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u000B123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithFileSeparator_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u001C123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithGroupSeparator_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u001D123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithRecordSeparator_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u001E123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithUnitSeparator_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u001F123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithDeleteCharacter_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u007F123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithNonBreakingSpace_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u00A0123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithEnSpace_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u2002123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithEmSpace_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u2003123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithThinSpace_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u2009123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithHairSpace_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u200A123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithZeroWidthSpace_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u200B123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithZeroWidthNonJoiner_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u200C123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithZeroWidthJoiner_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u200D123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithLeftToRightMark_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u200E123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithRightToLeftMark_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u200F123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithLeftToRightEmbedding_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u202A123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithPopDirectionalFormatting_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u202C123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithLeftToRightOverride_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u202D123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithRightToLeftOverride_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u202E123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithLeftToRightIsolate_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u2066123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithRightToLeftIsolate_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u2067123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithFirstStrongIsolate_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u2068123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithPopDirectionalIsolate_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u2069123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithInhibitSymmetricSwapping_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u206A123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithActivateSymmetricSwapping_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u206B123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithInhibitArabicFormShaping_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u206C123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithActivateArabicFormShaping_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u206D123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithNationalDigitShapes_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u206E123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }

  @Test
  void validate_PasswordWithNominalDigitShapes_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret\u206F123!")
        .build();

    assertDoesNotThrow(() -> LoginRequestValidator.validate(request));
  }
}
