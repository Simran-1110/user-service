package com.nuclei.user.util;


import com.nuclei.user.constants.AesConstants;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class AesEncryptor {

  // Load secret from env (base64-encoded). Fallback is for dev only.
  private static final byte[] SECRET = resolveSecret();

  private AesEncryptor() {}

  private static byte[] resolveSecret() {
    final String fromEnv = System.getenv("AES_SECRET");
    if (fromEnv != null && !fromEnv.isBlank()) {
      try {
        return Base64.getDecoder().decode(fromEnv);
      } catch (IllegalArgumentException ignore) {
        // fall through
      }
    }
    // Dev fallback
    return AesConstants.DEV_FALLBACK_SECRET.getBytes(StandardCharsets.UTF_8);
  }

  private static SecretKeySpec secretKey() {
    byte[] key = new byte[16]; // 128-bit key
    System.arraycopy(SECRET, 0, key, 0, Math.min(SECRET.length, 16));
    return new SecretKeySpec(key, AesConstants.AES_ALGO);
  }

  public static String encrypt(final String plainText) {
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

  public static String decrypt(final String cipherTextBase64) {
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
}
