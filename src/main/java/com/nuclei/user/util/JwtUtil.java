package com.nuclei.user.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;

public final class JwtUtil {
  private static final SecretKey KEY = Keys.hmacShaKeyFor(resolveSecret().getBytes(StandardCharsets.UTF_8));

  private JwtUtil() {}

  private static String resolveSecret() {
    final String fromEnv = System.getenv("JWT_SECRET");
    if (fromEnv == null || fromEnv.length() < 32) {
      throw new IllegalStateException("JWT_SECRET must be set as an environment variable (>= 32 chars).");
    }
    return fromEnv;
  }

  public static String generateToken(final String email, final String role, final String userId) {
    final Instant now = Instant.now();
    return Jwts.builder()
        .setSubject(email)
        .claim("role", role)
        .claim("userId", userId)
        .setIssuedAt(Date.from(now))
        .setExpiration(Date.from(now.plusSeconds(3600)))
        .signWith(KEY, SignatureAlgorithm.HS256)
        .compact();
  }

  public static Claims parseClaims(final String token) {
    return Jwts.parserBuilder()
        .setSigningKey(KEY)
        .build()
        .parseClaimsJws(token)
        .getBody();
  }

  public static boolean isAdminOrSuperAdmin(final String token) {
    try {
      final Claims claims = parseClaims(token);
      final String role = claims.get("role", String.class);
      return "ADMIN".equals(role) || "SUPER_ADMIN".equals(role);
    } catch (Exception ex) {
      return false;
    }
  }

  public static boolean isAdminOrSuperAdminRole(final String role) {
    return "ADMIN".equals(role) || "SUPER_ADMIN".equals(role);
  }
}
