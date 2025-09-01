package com.nuclei.user.grpc;

import lombok.Getter;

@Getter
public final class AuthContext {
  private final String userId;
  private final String role;

  public AuthContext(final String userId, final String role) {
    this.userId = userId;
    this.role = role;
  }
}


