package com.nuclei.user.grpc;

public final class AuthContext {
  private final String userId;
  private final String role;

  public AuthContext(final String userId, final String role) {

    this.userId = userId;
    this.role = role;
  }

  public String getUserId() {

    return userId;
  }

  public String getRole() {

    return role;
  }
}


