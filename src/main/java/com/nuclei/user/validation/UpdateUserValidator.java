package com.nuclei.user.validation;

import com.nuclei.user.v1.messages.UpdateUserRequest;

public final class UpdateUserValidator {

  private UpdateUserValidator() {}

  public static void validate(final UpdateUserRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("Request cannot be null");
    }
    if (request.getId() == null || request.getId().isBlank()) {
      throw new IllegalArgumentException("User ID is required for update");
    }
    if (request.hasEmail() && !request.getEmail().contains("@")) {
      throw new IllegalArgumentException("Invalid email format");
    }
    if (request.hasPassword() && request.getPassword().length() < 8) {
      throw new IllegalArgumentException("Password must be at least 8 characters long");
    }
  }
}
