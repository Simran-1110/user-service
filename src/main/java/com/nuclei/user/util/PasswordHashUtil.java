package com.nuclei.user.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

public final class PasswordHashUtil {
  private static final PasswordEncoder ENCODER = new BCryptPasswordEncoder(10);

  private PasswordHashUtil() {}

  public static String hashPassword(final String password) {
    if (password == null) {
      throw new IllegalArgumentException("password cannot be null");
    }
    return ENCODER.encode(password);
  }

  public static boolean matches(final String rawPassword, final String hashed) {
    return ENCODER.matches(rawPassword, hashed);
  }
}


