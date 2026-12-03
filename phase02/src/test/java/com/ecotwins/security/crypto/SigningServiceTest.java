package com.ecotwins.security.crypto;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SigningServiceTest {

    private final SigningService service = new SigningService();

    @Test
    void validSignVerify() {
        KeyPair kp = service.generateKeyPair();
        byte[] data = "emergency".getBytes(StandardCharsets.UTF_8);
        byte[] sig = service.sign(kp.getPrivate(), data);
        assertTrue(service.verify(kp.getPublic(), data, sig));
    }

    @Test
    void wrongKeyRejected() {
        KeyPair a = service.generateKeyPair();
        KeyPair b = service.generateKeyPair();
        byte[] data = "x".getBytes(StandardCharsets.UTF_8);
        byte[] sig = service.sign(a.getPrivate(), data);
        assertFalse(service.verify(b.getPublic(), data, sig));
    }

    @Test
    void tamperedDataRejected() {
        KeyPair kp = service.generateKeyPair();
        byte[] data = "hello".getBytes(StandardCharsets.UTF_8);
        byte[] sig = service.sign(kp.getPrivate(), data);
        byte[] tampered = "hellO".getBytes(StandardCharsets.UTF_8);
        assertFalse(service.verify(kp.getPublic(), tampered, sig));
    }

    @Test
    void tamperedSignatureRejected() {
        KeyPair kp = service.generateKeyPair();
        byte[] data = "data".getBytes(StandardCharsets.UTF_8);
        byte[] sig = service.sign(kp.getPrivate(), data);
        byte[] bad = sig.clone();
        bad[0] ^= 0x01;
        assertFalse(service.verify(kp.getPublic(), data, bad));
    }

    @Test
    void invalidSignatureReturnsFalseNotThrow() {
        KeyPair kp = service.generateKeyPair();
        byte[] data = "d".getBytes(StandardCharsets.UTF_8);
        assertFalse(service.verify(kp.getPublic(), data, new byte[]{1, 2, 3}));
        assertFalse(service.verify(kp.getPublic(), data, new byte[0]));
        assertFalse(service.verify(null, data, new byte[64]));
        assertFalse(service.verify(kp.getPublic(), null, new byte[64]));
        assertFalse(service.verify(kp.getPublic(), data, null));
    }

    @Test
    void signingIsDeterministicForSameInputButKeysDiffer() {
        KeyPair kp = service.generateKeyPair();
        byte[] data = "same".getBytes(StandardCharsets.UTF_8);
        byte[] s1 = service.sign(kp.getPrivate(), data);
        byte[] s2 = service.sign(kp.getPrivate(), data);
        assertArrayEquals(s1, s2); // Ed25519 is deterministic
        KeyPair other = service.generateKeyPair();
        assertFalse(service.verify(other.getPublic(), data, s1));
    }
}
