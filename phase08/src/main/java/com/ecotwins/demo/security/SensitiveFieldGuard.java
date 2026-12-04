package com.ecotwins.demo.security;

import com.ecotwins.demo.error.DemoException;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Strict redaction guard.
 *
 * <p>Rejects or removes any field whose key or text contains a forbidden token:
 * {@code description}, {@code payload}, {@code privateKey}, {@code signature},
 * {@code ciphertext}, {@code secret}, {@code credential}, {@code wrappedKey}, {@code iv}.
 *
 * <p>{@code iv} is matched as a standalone token (camelCase/separator boundary or
 * exact name), never inside benign words like {@code active} or {@code received}.
 */
public final class SensitiveFieldGuard {

    /** Forbidden tokens (lowercased; {@code iv} handled as a standalone token). */
    public static final List<String> FORBIDDEN_TOKENS = List.of(
            "description", "payload", "privatekey", "signature", "ciphertext",
            "secret", "credential", "wrappedkey", "iv");

    public static final String REDACTED = "[REDACTED]";

    private SensitiveFieldGuard() {
    }

    /** True if key or text contains a forbidden token. */
    public static boolean isSensitiveKey(String keyOrText) {
        if (keyOrText == null) {
            return false;
        }
        String lower = keyOrText.toLowerCase(Locale.ROOT);
        String compact = lower.replaceAll("[^a-z0-9]", "");
        for (String token : FORBIDDEN_TOKENS) {
            if (token.equals("iv")) {
                if (containsStandaloneIv(lower, keyOrText)) {
                    return true;
                }
            } else if (compact.contains(token)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Remove sensitive key=value pairs, forbidden token occurrences and PEM blocks.
     * Returns a safe string.
     */
    public static String sanitize(String text) {
        if (text == null) {
            return null;
        }
        String out = text;
        out = out.replaceAll("(?s)-----BEGIN [^-]+-----.*?-----END [^-]+-----", REDACTED);
        // drop sensitive key=value / key: value pairs entirely
        String[] tokens = {"description", "payload", "privateKey", "private-key", "private_key",
                "signature", "ciphertext", "secret", "credential", "wrappedKey", "wrapped-key",
                "wrapped_key", "iv", "nonce"};
        for (String t : tokens) {
            out = out.replaceAll("(?i)" + java.util.regex.Pattern.quote(t) + "\\s*[=:]\\s*[^,;\\s]+", "");
        }
        // remove any remaining standalone forbidden token occurrences
        for (String token : FORBIDDEN_TOKENS) {
            out = removeToken(out, token);
        }
        return out.trim();
    }

    /** Throw {@link DemoException} if text still contains forbidden content. */
    public static void requireRedacted(String text) {
        if (isSensitiveKey(text)) {
            throw new DemoException("forbidden sensitive content present");
        }
    }

    /** Convenience: sanitize then verify. */
    public static String sanitizeAndRequire(String text) {
        String s = sanitize(text);
        requireRedacted(s);
        return s;
    }

    public static String sanitizeKeyValue(String key, String value) {
        Objects.requireNonNull(key, "key must not be null");
        if (isSensitiveKey(key)) {
            return REDACTED;
        }
        return sanitize(value);
    }

    private static boolean containsStandaloneIv(String lower, String original) {
        if (lower.equals("iv")) {
            return true;
        }
        if (java.util.regex.Pattern.compile("(^|[^a-zA-Z0-9])iv([^a-zA-Z0-9]|$)").matcher(original).find()) {
            return true;
        }
        if (java.util.regex.Pattern.compile("[a-z0-9]iv([A-Z0-9_-]|$)").matcher(original).find()) {
            return true;
        }
        if (java.util.regex.Pattern.compile("(^|[^a-zA-Z0-9])iv[A-Z0-9_]").matcher(original).find()) {
            return true;
        }
        return java.util.regex.Pattern.compile("(iv|IV)$").matcher(original).find();
    }

    private static String removeToken(String text, String lowerToken) {
        if (lowerToken.equals("iv")) {
            return text.replaceAll("(?i)(^|[^a-zA-Z0-9])iv([^a-zA-Z0-9]|$)", "$1$2");
        }
        return text.replaceAll("(?i)" + java.util.regex.Pattern.quote(lowerToken), "");
    }
}
