package com.nuclei.user.validation;

import com.nuclei.user.v1.messages.LoginRequest;

public final class LoginRequestValidator {

  private LoginRequestValidator() {}

  public static void validate(final LoginRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("Request cannot be null");
    }
    if (request.getEmail() == null || request.getEmail().isBlank()) {
      throw new IllegalArgumentException("Email is required");
    }
    if (!request.getEmail().contains("@")) {
      throw new IllegalArgumentException("Invalid email format");
    }
    if (request.getPassword() == null || request.getPassword().isBlank()) {
      throw new IllegalArgumentException("Password is required");
    }
  }
}
