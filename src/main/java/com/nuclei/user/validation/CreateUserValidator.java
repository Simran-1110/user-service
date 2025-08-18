package com.nuclei.user.validation;

import com.nuclei.user.v1.messages.CreateUserRequest;

public final class CreateUserValidator {

  private CreateUserValidator() {}

  public static void validate(final CreateUserRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("Request cannot be null");
    }

    // Full name: not null/blank, at least 2 characters, only letters & spaces
    if (request.getFullName().isBlank() ||
        !request.getFullName().matches("^[A-Za-z ]{2,100}$")) {
      throw new IllegalArgumentException("Full name must contain only letters and spaces (2–100 chars)");
    }

    // Email: basic RFC-like check
    if (request.getEmail().isBlank() ||
        !request.getEmail().matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
      throw new IllegalArgumentException("Invalid email format");
    }

    // Phone: only digits, 10–15 length
    if (request.getPhone().isBlank() ||
        !request.getPhone().matches("^\\d{10,15}$")) {
      throw new IllegalArgumentException("Phone must be 10–15 digits");
    }

    // Password: at least 8 chars, must contain upper, lower, digit, special char
    if (request.getPassword().isBlank() ||
        !request.getPassword().matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$")) {
      throw new IllegalArgumentException("Password must be 8+ chars with upper, lower, digit, and special char");
    }



  }
}
