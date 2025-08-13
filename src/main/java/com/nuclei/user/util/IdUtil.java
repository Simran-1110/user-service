package com.nuclei.user.util;

public final class IdUtil {

  private IdUtil() {}

  /**
   * Parse a String id into Long. Throws IllegalArgumentException if invalid.
   */
  public static Long parseId(final String id) {
    if (id == null || id.isEmpty()) {
      throw new IllegalArgumentException("id must be provided");
    }
    try {
      return Long.valueOf(id);
    } catch (NumberFormatException ex) {
      throw new IllegalArgumentException("Invalid id format: " + id, ex);
    }
  }
}
