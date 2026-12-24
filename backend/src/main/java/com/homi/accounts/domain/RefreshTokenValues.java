package com.homi.accounts.domain;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Generates opaque 256-bit refresh token values and their stored SHA-256 hashes (API.md §3.1). */
public final class RefreshTokenValues {

    private static final int TOKEN_BYTES = 32;
    /** Keeps this use of the server key separate from signing access tokens. */
    private static final String SUCCESSOR_LABEL = "homi-refresh-rotation:";
    private static final SecureRandom RANDOM = new SecureRandom();

    private RefreshTokenValues() {
    }

    public static String newValue() {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * The value that replaces {@code value} when it is rotated. Derived with a server-side key, so
     * the server can hand out the same new token again within the grace window without storing it
     * (API6), while someone who only has the old token cannot compute the new one.
     */
    public static String successor(String value, byte[] serverKey) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(serverKey, "HmacSHA256"));
            byte[] derived = mac.doFinal((SUCCESSOR_LABEL + value).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(derived);
        } catch (GeneralSecurityException impossible) {
            throw new IllegalStateException("HmacSHA256 is required by every Java platform", impossible);
        }
    }

    public static String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is required by every Java platform", impossible);
        }
    }
}
