package com.nuclei.user.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public final class HashUtil {
  private HashUtil() {}

  public static String sha256Hex(final String input) {
    try {
      final MessageDigest md = MessageDigest.getInstance("SHA-256");
      final byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
      final StringBuilder sb = new StringBuilder(bytes.length * 2);
      for (final byte b : bytes) {
        sb.append(String.format("%02x", b));
      }
      return sb.toString();
    } catch (Exception ex) {
      throw new IllegalStateException("Failed to compute hash", ex);
    }
  }
}


