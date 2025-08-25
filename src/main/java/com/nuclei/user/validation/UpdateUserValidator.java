package com.nuclei.user.validation;

import com.nuclei.user.v1.messages.UpdateUserRequest;
import java.util.regex.Pattern;

public final class UpdateUserValidator {

  private UpdateUserValidator() {}

  // Email validation pattern
  private static final Pattern EMAIL_PATTERN = Pattern.compile(
      "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$"
  );

  // Phone validation pattern - allows various formats
  private static final Pattern PHONE_PATTERN = Pattern.compile(
      "^[+]?[0-9\\s\\-\\(\\)\\.]{7,20}$"
  );

  // Password validation pattern
  private static final Pattern PASSWORD_PATTERN = Pattern.compile(
      "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$"
  );

  public static void validate(final UpdateUserRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("Request cannot be null");
    }

    // Validate userId
    if (request.getUserId() == null || request.getUserId().trim().isEmpty()) {
      throw new IllegalArgumentException("userId cannot be empty");
    }

    // Validate email if provided
    if (request.hasEmail()) {
      final String email = request.getEmail();
      if (email == null || email.trim().isEmpty()) {
        throw new IllegalArgumentException("Email cannot be empty");
      }
      if (!EMAIL_PATTERN.matcher(email).matches()) {
        throw new IllegalArgumentException("Invalid email format");
      }
    }

    // Validate password if provided
    if (request.hasPassword()) {
      final String password = request.getPassword();
      if (password == null || password.trim().isEmpty()) {
        throw new IllegalArgumentException("Password cannot be empty");
      }
      if (password.length() < 8) {
        throw new IllegalArgumentException("Password must be at least 8 characters");
      }
      if (!PASSWORD_PATTERN.matcher(password).matches()) {
        throw new IllegalArgumentException("Password must contain at least one uppercase letter, one lowercase letter, one number, and one special character");
      }
    }

    // Validate phone if provided
    if (request.hasPhone()) {
      final String phone = request.getPhone();
      if (phone == null || phone.trim().isEmpty()) {
        throw new IllegalArgumentException("Phone cannot be empty");
      }
      if (!PHONE_PATTERN.matcher(phone).matches()) {
        throw new IllegalArgumentException("Invalid phone number format");
      }
    }

    // Validate full name if provided
    if (request.hasFullName()) {
      final String fullName = request.getFullName();
      if (fullName == null || fullName.trim().isEmpty()) {
        throw new IllegalArgumentException("Full name cannot be empty");
      }
      if (fullName.trim().length() < 2) {
        throw new IllegalArgumentException("Full name must be at least 2 characters");
      }
    }
  }
}