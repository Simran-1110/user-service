package com.nuclei.user.grpc;

public final class AuthContext {
  private final String subjectEmail;
  private final String role;

  public AuthContext(final String subjectEmail, final String role) {

    this.subjectEmail = subjectEmail;
    this.role = role;
  }

  public String getSubjectEmail() {

    return subjectEmail;
  }

  public String getRole() {

    return role;
  }
}


