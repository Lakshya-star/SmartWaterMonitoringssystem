package com.smartwater.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Utility class for hashing and verifying passwords using SHA-256 + salt.
 * Drop-in replacement — no extra Maven dependency required.
 */
public final class PasswordUtils {

    private PasswordUtils() {
    }

    /**
     * Hashes a plain-text password with a random salt.
     * Returns a string in the format: base64(salt):base64(hash)
     */
    public static String hash(String plainPassword) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            byte[] hash = sha256(salt, plainPassword);
            return Base64.getEncoder().encodeToString(salt)
                + ":" + Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    /**
     * Verifies a plain-text password against a stored hash string.
     */
    public static boolean verify(String plainPassword, String storedHash) {
        try {
            String[] parts = storedHash.split(":", 2);
            if (parts.length != 2) {
                return false;
            }
            byte[] salt = Base64.getDecoder().decode(parts[0]);
            byte[] expectedHash = Base64.getDecoder().decode(parts[1]);
            byte[] actualHash = sha256(salt, plainPassword);
            // Constant-time comparison to prevent timing attacks
            if (expectedHash.length != actualHash.length) {
                return false;
            }
            int diff = 0;
            for (int i = 0; i < expectedHash.length; i++) {
                diff |= expectedHash[i] ^ actualHash[i];
            }
            return diff == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static byte[] sha256(byte[] salt, String password) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update(salt);
        return digest.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}