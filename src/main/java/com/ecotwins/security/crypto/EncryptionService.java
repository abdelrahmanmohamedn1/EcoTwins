package com.ecotwins.security.crypto;

import com.ecotwins.security.error.IntegrityException;
import com.ecotwins.security.error.SecurityLayerException;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Arrays;

/**
 * Hybrid public-key encryption (FR-012, FR-014). Uses JDK {@code javax.crypto} only.
 *
 * <ul>
 *   <li>content key: fresh random 32-byte AES-256 key per message;</li>
 *   <li>AES-256-GCM with a fresh random 12-byte IV per message, 128-bit authentication tag;</li>
 *   <li>content key wrapped with recipient RSA-2048 public key, OAEP-SHA-256 / MGF1-SHA-256
 *       ({@code RSA/ECB/OAEPWithSHA-256AndMGF1Padding});</li>
 *   <li>tampered ciphertext/tag/wrapped key or wrong recipient key &rarr; {@link IntegrityException}; fail closed;</li>
 *   <li>no plaintext is ever logged or embedded in exception messages.</li>
 * </ul>
 */
public final class EncryptionService {

    public static final String RSA_ALGORITHM = "RSA";
    public static final int RSA_KEY_SIZE = 2048;
    public static final String RSA_OAEP_TRANSFORMATION = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding";
    public static final String AES_TRANSFORMATION = "AES/GCM/NoPadding";
    public static final int AES_KEY_SIZE_BYTES = 32; // AES-256
    public static final int GCM_IV_SIZE_BYTES = 12;  // 96-bit IV
    public static final int GCM_TAG_SIZE_BITS = 128;

    private final SecureRandomProvider random;

    public EncryptionService() {
        this(new SecureRandomProvider());
    }

    public EncryptionService(SecureRandomProvider random) {
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        this.random = random;
    }

    /** Generate a fresh RSA-2048 key pair for key wrapping. */
    public KeyPair generateEncryptionKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance(RSA_ALGORITHM);
            generator.initialize(RSA_KEY_SIZE, new java.security.SecureRandom());
            return generator.generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new SecurityLayerException("RSA-2048 key generation failed", e);
        }
    }

    /**
     * Encrypt {@code plaintext} for {@code recipientPublicKey}.
     * Fresh random AES-256 key and 12-byte IV per call.
     */
    public EncryptedPayload encrypt(byte[] plaintext, PublicKey recipientPublicKey) {
        if (plaintext == null) {
            throw new SecurityLayerException("plaintext must not be null");
        }
        if (recipientPublicKey == null) {
            throw new SecurityLayerException("recipient public key must not be null");
        }
        byte[] aesKey = random.randomBytes(AES_KEY_SIZE_BYTES);
        byte[] iv = random.randomBytes(GCM_IV_SIZE_BYTES);
        try {
            SecretKey contentKey = new SecretKeySpec(aesKey, "AES");
            Cipher aes = Cipher.getInstance(AES_TRANSFORMATION);
            aes.init(Cipher.ENCRYPT_MODE, contentKey, new GCMParameterSpec(GCM_TAG_SIZE_BITS, iv));
            byte[] ciphertext = aes.doFinal(plaintext);

            Cipher wrapCipher = Cipher.getInstance(RSA_OAEP_TRANSFORMATION);
            wrapCipher.init(Cipher.WRAP_MODE, recipientPublicKey);
            byte[] wrappedKey = wrapCipher.wrap(contentKey);

            return new EncryptedPayload(wrappedKey, iv, ciphertext);
        } catch (GeneralSecurityException e) {
            throw new SecurityLayerException("encryption failed", e);
        } finally {
            Arrays.fill(aesKey, (byte) 0);
            Arrays.fill(iv, (byte) 0);
        }
    }

    /**
     * Decrypt {@code payload} with {@code recipientPrivateKey}.
     *
     * @throws IntegrityException on tampered ciphertext/tag/wrapped key, wrong recipient key, or any decryption failure
     */
    public byte[] decrypt(EncryptedPayload payload, PrivateKey recipientPrivateKey) {
        if (payload == null) {
            throw new IntegrityException("encrypted payload must not be null");
        }
        if (recipientPrivateKey == null) {
            throw new IntegrityException("recipient private key must not be null");
        }
        byte[] wrappedKey = payload.wrappedKey();
        byte[] iv = payload.iv();
        byte[] ciphertext = payload.ciphertext();
        SecretKey contentKey;
        try {
            Cipher unwrapCipher = Cipher.getInstance(RSA_OAEP_TRANSFORMATION);
            unwrapCipher.init(Cipher.UNWRAP_MODE, recipientPrivateKey);
            contentKey = (SecretKey) unwrapCipher.unwrap(wrappedKey, "AES", Cipher.SECRET_KEY);
        } catch (GeneralSecurityException | RuntimeException e) {
            throw new IntegrityException("failed to unwrap content key (wrong recipient key or tampered wrapped key)");
        }
        try {
            Cipher aes = Cipher.getInstance(AES_TRANSFORMATION);
            aes.init(Cipher.DECRYPT_MODE, contentKey, new GCMParameterSpec(GCM_TAG_SIZE_BITS, iv));
            return aes.doFinal(ciphertext);
        } catch (BadPaddingException | IllegalBlockSizeException e) {
            throw new IntegrityException("ciphertext integrity check failed");
        } catch (GeneralSecurityException e) {
            throw new IntegrityException("decryption failed", e);
        } finally {
            byte[] encoded = contentKey.getEncoded();
            if (encoded != null) {
                Arrays.fill(encoded, (byte) 0);
            }
        }
    }
}
