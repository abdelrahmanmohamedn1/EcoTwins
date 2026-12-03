package com.ecotwins.security.crypto;

import com.ecotwins.security.error.SecurityLayerException;

import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;

/**
 * Ed25519 digital signatures (FR-015). Uses JDK {@code java.security} only.
 *
 * <ul>
 *   <li>algorithm {@code Ed25519};</li>
 *   <li>{@link #verify} returns {@code false} on any invalid signature/key &mdash; never throws for bad input;</li>
 *   <li>signing failures are unchecked; no key material is logged.</li>
 * </ul>
 */
public final class SigningService {

    public static final String ALGORITHM = "Ed25519";

    /** Generate a fresh Ed25519 key pair. */
    public KeyPair generateKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance(ALGORITHM);
            return generator.generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new SecurityLayerException("Ed25519 key generation failed", e);
        }
    }

    /** Sign {@code data} with {@code signer}. */
    public byte[] sign(PrivateKey signer, byte[] data) {
        if (signer == null) {
            throw new SecurityLayerException("signing key must not be null");
        }
        if (data == null) {
            throw new SecurityLayerException("data to sign must not be null");
        }
        try {
            Signature signature = Signature.getInstance(ALGORITHM);
            signature.initSign(signer);
            signature.update(data);
            return signature.sign();
        } catch (GeneralSecurityException e) {
            // Do not include key material or data in the message.
            throw new SecurityLayerException("Ed25519 signing failed", e);
        }
    }

    /** Verify {@code signature} over {@code data}; returns {@code false} rather than throwing on invalid signatures. */
    public boolean verify(PublicKey publicKey, byte[] data, byte[] signature) {
        if (publicKey == null || data == null || signature == null || signature.length == 0) {
            return false;
        }
        try {
            Signature verifier = Signature.getInstance(ALGORITHM);
            verifier.initVerify(publicKey);
            verifier.update(data);
            return verifier.verify(signature);
        } catch (GeneralSecurityException | RuntimeException e) {
            return false;
        }
    }
}
