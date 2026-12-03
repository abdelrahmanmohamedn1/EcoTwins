package com.ecotwins.security.crypto;

import com.ecotwins.security.error.IntegrityException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EncryptionServiceTest {

    private final EncryptionService service = new EncryptionService();

    @Test
    void encryptDecryptRoundTrip() {
        KeyPair rsa = service.generateEncryptionKeyPair();
        byte[] plaintext = "sensitive sensor reading".getBytes(StandardCharsets.UTF_8);
        EncryptedPayload enc = service.encrypt(plaintext, rsa.getPublic());
        byte[] recovered = service.decrypt(enc, rsa.getPrivate());
        assertArrayEquals(plaintext, recovered);
    }

    @Test
    void roundTripEmptyPayload() {
        KeyPair rsa = service.generateEncryptionKeyPair();
        EncryptedPayload enc = service.encrypt(new byte[0], rsa.getPublic());
        assertArrayEquals(new byte[0], service.decrypt(enc, rsa.getPrivate()));
    }

    @Test
    void freshKeyAndIvPerMessage() {
        KeyPair rsa = service.generateEncryptionKeyPair();
        byte[] pt = "same".getBytes(StandardCharsets.UTF_8);
        EncryptedPayload a = service.encrypt(pt, rsa.getPublic());
        EncryptedPayload b = service.encrypt(pt, rsa.getPublic());
        assertNotEquals(a, b); // fresh key + IV => different ciphertext
        assertFalse(java.util.Arrays.equals(a.iv(), b.iv()));
        assertFalse(java.util.Arrays.equals(a.wrappedKey(), b.wrappedKey()));
    }

    @Test
    void tamperedCiphertextRejected() {
        KeyPair rsa = service.generateEncryptionKeyPair();
        EncryptedPayload enc = service.encrypt("data".getBytes(StandardCharsets.UTF_8), rsa.getPublic());
        byte[] ct = enc.ciphertext();
        ct[0] ^= 0x01;
        EncryptedPayload tampered = new EncryptedPayload(enc.wrappedKey(), enc.iv(), ct);
        assertThrows(IntegrityException.class, () -> service.decrypt(tampered, rsa.getPrivate()));
    }

    @Test
    void tamperedTagRejected() {
        KeyPair rsa = service.generateEncryptionKeyPair();
        EncryptedPayload enc = service.encrypt("data".getBytes(StandardCharsets.UTF_8), rsa.getPublic());
        byte[] ct = enc.ciphertext();
        ct[ct.length - 1] ^= 0x01; // flip tag bit
        assertThrows(IntegrityException.class, () -> service.decrypt(new EncryptedPayload(enc.wrappedKey(), enc.iv(), ct), rsa.getPrivate()));
    }

    @Test
    void tamperedIvRejected() {
        KeyPair rsa = service.generateEncryptionKeyPair();
        EncryptedPayload enc = service.encrypt("data".getBytes(StandardCharsets.UTF_8), rsa.getPublic());
        byte[] iv = enc.iv();
        iv[0] ^= 0x01;
        assertThrows(IntegrityException.class, () -> service.decrypt(new EncryptedPayload(enc.wrappedKey(), iv, enc.ciphertext()), rsa.getPrivate()));
    }

    @Test
    void tamperedWrappedKeyRejected() {
        KeyPair rsa = service.generateEncryptionKeyPair();
        EncryptedPayload enc = service.encrypt("data".getBytes(StandardCharsets.UTF_8), rsa.getPublic());
        byte[] wrapped = enc.wrappedKey();
        wrapped[0] ^= 0x01;
        assertThrows(IntegrityException.class, () -> service.decrypt(new EncryptedPayload(wrapped, enc.iv(), enc.ciphertext()), rsa.getPrivate()));
    }

    @Test
    void wrongRecipientDecryptionFails() {
        KeyPair rsa = service.generateEncryptionKeyPair();
        KeyPair other = service.generateEncryptionKeyPair();
        EncryptedPayload enc = service.encrypt("secret".getBytes(StandardCharsets.UTF_8), rsa.getPublic());
        assertThrows(IntegrityException.class, () -> service.decrypt(enc, other.getPrivate()));
    }

    @Test
    void noPlaintextLeakInCiphertext() {
        KeyPair rsa = service.generateEncryptionKeyPair();
        byte[] plaintext = "TOPSECRET-PAYLOAD-MARKER".getBytes(StandardCharsets.UTF_8);
        EncryptedPayload enc = service.encrypt(plaintext, rsa.getPublic());
        byte[] ct = enc.ciphertext();
        // plaintext bytes must not appear in ciphertext
        assertFalse(containsSubsequence(ct, plaintext));
        // exception messages must not contain plaintext
        try {
            byte[] bad = ct.clone();
            bad[0] ^= 1;
            service.decrypt(new EncryptedPayload(enc.wrappedKey(), enc.iv(), bad), rsa.getPrivate());
        } catch (IntegrityException e) {
            assertFalse(String.valueOf(e.getMessage()).contains("TOPSECRET"));
        }
    }

    @Test
    void rsa2048KeyPair() {
        KeyPair kp = service.generateEncryptionKeyPair();
        org.junit.jupiter.api.Assertions.assertEquals(2048,
                ((java.security.interfaces.RSAPublicKey) kp.getPublic()).getModulus().bitLength());
    }

    private static boolean containsSubsequence(byte[] haystack, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= haystack.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) {
                    continue outer;
                }
            }
            return true;
        }
        return false;
    }

    @Test
    void decryptNullArgsFailClosed() {
        KeyPair rsa = service.generateEncryptionKeyPair();
        assertThrows(IntegrityException.class, () -> service.decrypt(null, rsa.getPrivate()));
        assertDoesNotThrow(() -> service.encrypt(new byte[1], rsa.getPublic()));
    }
}
