package com.nuclei.user.util;

import com.nuclei.user.constants.AesConstants;
import com.nuclei.user.grpc.AuthContext;
import com.nuclei.user.grpc.AuthServerInterceptor;
import com.nuclei.user.v1.messages.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

/**
 * Consolidated security utilities for JWT, password hashing, encryption, and authorization.
 * Consolidates functionality from multiple utility classes into a single, cohesive security module.
 */
@Slf4j
public final class SecurityUtils {
    
    // JWT Configuration
    private static final SecretKey JWT_KEY = Keys.hmacShaKeyFor(resolveJwtSecret().getBytes(StandardCharsets.UTF_8));
    
    // Password Hashing Configuration
    private static final PasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder(10);
    
    // AES Configuration
    private static final byte[] AES_SECRET = resolveAesSecret();
    
    private SecurityUtils() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }
    
    // ==================== JWT UTILITIES ====================
    
    /**
     * Generate JWT token for user authentication
     */
    public static String generateJwtToken(final String email, final String role, final String userId) {
        final Instant now = Instant.now();
        return Jwts.builder()
                .setSubject(email)
                .claim("role", role)
                .claim("userId", userId)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plusSeconds(3600)))
                .signWith(JWT_KEY, SignatureAlgorithm.HS256)
                .compact();
    }
    
    /**
     * Parse JWT claims from token
     */
    public static Claims parseJwtClaims(final String token) {
        return Jwts.parserBuilder()
                .setSigningKey(JWT_KEY)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
    
    /**
     * Check if token represents admin or super admin role
     */
    public static boolean isAdminOrSuperAdminFromToken(final String token) {
        try {
            final Claims claims = parseJwtClaims(token);
            final String role = claims.get("role", String.class);
            return isAdminOrSuperAdminRole(role);
        } catch (Exception ex) {
            return false;
        }
    }
    
    /**
     * Check if role is admin or super admin
     */
    public static boolean isAdminOrSuperAdminRole(final String role) {
        return "ADMIN".equals(role) || "SUPER_ADMIN".equals(role);
    }
    
    // ==================== PASSWORD UTILITIES ====================
    
    /**
     * Hash password using BCrypt
     */
    public static String hashPassword(final String password) {
        if (password == null) {
            throw new IllegalArgumentException("password cannot be null");
        }
        return PASSWORD_ENCODER.encode(password);
    }
    
    /**
     * Verify password against hash
     */
    public static boolean verifyPassword(final String rawPassword, final String hashed) {
        return PASSWORD_ENCODER.matches(rawPassword, hashed);
    }
    
    // ==================== HASHING UTILITIES ====================
    
    /**
     * Generate SHA-256 hash of input string
     */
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
    
    // ==================== ENCRYPTION UTILITIES ====================
    
    /**
     * Encrypt string using AES-GCM
     */
    public static String encryptAes(final String plainText) {
        try {
            final byte[] iv = new byte[AesConstants.IV_LENGTH];
            new SecureRandom().nextBytes(iv);

            final Cipher cipher = Cipher.getInstance(AesConstants.AES_GCM_NO_PADDING);
            final GCMParameterSpec spec = new GCMParameterSpec(AesConstants.GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey(), spec);

            final byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            final byte[] result = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, result, 0, iv.length);
            System.arraycopy(cipherText, 0, result, iv.length, cipherText.length);

            return Base64.getEncoder().encodeToString(result);
        } catch (Exception ex) {
            throw new IllegalStateException("Encryption failed", ex);
        }
    }
    
    /**
     * Decrypt string using AES-GCM
     */
    public static String decryptAes(final String cipherTextBase64) {
        try {
            final byte[] data = Base64.getDecoder().decode(cipherTextBase64);
            final byte[] iv = new byte[AesConstants.IV_LENGTH];
            final byte[] cipherText = new byte[data.length - AesConstants.IV_LENGTH];

            System.arraycopy(data, 0, iv, 0, AesConstants.IV_LENGTH);
            System.arraycopy(data, AesConstants.IV_LENGTH, cipherText, 0, cipherText.length);

            final Cipher cipher = Cipher.getInstance(AesConstants.AES_GCM_NO_PADDING);
            final GCMParameterSpec spec = new GCMParameterSpec(AesConstants.GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), spec);

            final byte[] plain = cipher.doFinal(cipherText);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new IllegalStateException("Decryption failed", ex);
        }
    }
    
    // ==================== AUTHORIZATION UTILITIES ====================
    
    /**
     * Check if current request is authorized for the given user
     */
    public static void authorizeUserAccess(final User targetUser) {
        final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
        log.debug("Checking authorization for user: {}", targetUser.getUserId());
        
        if (auth == null) {
            throw Status.UNAUTHENTICATED
                    .withDescription("Missing/invalid token")
                    .asRuntimeException();
        }

        final boolean allowed = isAdminOrSuperAdminRole(auth.getRole()) || 
                               targetUser.getUserId().equals(auth.getUserId());

        if (!allowed) {
            log.debug("Access denied for user: {} by user: {}", targetUser.getUserId(), auth.getUserId());
            throw Status.PERMISSION_DENIED
                    .withDescription("Forbidden")
                    .asRuntimeException();
        }
        
        log.debug("Access granted for user: {}", targetUser.getUserId());
    }
    
    /**
     * Check if current user has admin privileges
     */
    public static boolean isCurrentUserAdmin() {
        final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
        return auth != null && isAdminOrSuperAdminRole(auth.getRole());
    }
    
    /**
     * Get current user ID from auth context
     */
    public static String getCurrentUserId() {
        final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
        if (auth == null) {
            throw new IllegalStateException("No authentication context available");
        }
        return auth.getUserId();
    }
    
    /**
     * Get current user role from auth context
     */
    public static String getCurrentUserRole() {
        final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
        if (auth == null) {
            throw new IllegalStateException("No authentication context available");
        }
        return auth.getRole();
    }
    
    // ==================== PRIVATE HELPER METHODS ====================
    
    private static String resolveJwtSecret() {
        final String fromEnv = System.getenv("JWT_SECRET");
        if (fromEnv == null || fromEnv.length() < 32) {
            throw new IllegalStateException("JWT_SECRET must be set as an environment variable (>= 32 chars).");
        }
        return fromEnv;
    }
    
    private static byte[] resolveAesSecret() {
        final String fromEnv = System.getenv("AES_SECRET");
        if (fromEnv != null && !fromEnv.isBlank()) {
            try {
                return Base64.getDecoder().decode(fromEnv);
            } catch (IllegalArgumentException ignore) {
                // Fall back to default secret
            }
        }
        return AesConstants.DEV_FALLBACK_SECRET.getBytes(StandardCharsets.UTF_8);
    }
    
    private static SecretKeySpec secretKey() {
        final byte[] key = new byte[16]; // 128-bit key
        System.arraycopy(AES_SECRET, 0, key, 0, Math.min(AES_SECRET.length, 16));
        return new SecretKeySpec(key, AesConstants.AES_ALGO);
    }
}
