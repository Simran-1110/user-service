package com.nuclei.user.constants;

public final class AesConstants {

  private AesConstants() {}

  public static final String AES_ALGO = "AES";
  public static final String AES_GCM_NO_PADDING = "AES/GCM/NoPadding";

  // AES-GCM requires 128-bit authentication tag (fixed)
  public static final int GCM_TAG_LENGTH = 128;

  // IV length for AES-GCM: 12 bytes recommended
  public static final int IV_LENGTH = 12;

  // Default fallback key (for dev only; must be overridden in prod by AES_SECRET env var)
  public static final String DEV_FALLBACK_SECRET = "dev_default_aes_key";
}
