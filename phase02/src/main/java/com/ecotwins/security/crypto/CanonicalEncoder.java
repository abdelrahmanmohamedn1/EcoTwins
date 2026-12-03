package com.ecotwins.security.crypto;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Deterministic, canonical, length-prefixed signing-input encoder (FR-015, FR-032).
 *
 * <ul>
 *   <li>strings are UTF-8 with a 4-byte big-endian byte-length prefix;</li>
 *   <li>raw byte fields are written verbatim with a 4-byte big-endian length prefix;</li>
 *   <li>longs are written as 8-byte big-endian;</li>
 *   <li>field order is explicit; output never depends on JSON or map iteration order.</li>
 * </ul>
 *
 * Length prefixing makes field boundaries unambiguous: {@code ("ab","c")} and
 * {@code ("a","bc")} produce different bytes. Null fields are rejected (fail closed).
 */
public final class CanonicalEncoder {

    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final DataOutputStream out = new DataOutputStream(buffer);

    /** Append a length-prefixed UTF-8 string. */
    public CanonicalEncoder addString(String value) {
        Objects.requireNonNull(value, "string field must not be null");
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        writeInt(bytes.length);
        writeBytesRaw(bytes);
        return this;
    }

    /** Append a length-prefixed raw byte field. */
    public CanonicalEncoder addBytes(byte[] value) {
        Objects.requireNonNull(value, "byte field must not be null");
        writeInt(value.length);
        writeBytesRaw(value.clone());
        return this;
    }

    /** Append an 8-byte big-endian long. */
    public CanonicalEncoder addLong(long value) {
        try {
            out.writeLong(value);
        } catch (IOException e) {
            throw new IllegalStateException("canonical encoding failed", e);
        }
        return this;
    }

    /** Snapshot of the encoded bytes. */
    public byte[] toByteArray() {
        try {
            out.flush();
        } catch (IOException e) {
            throw new IllegalStateException("canonical encoding failed", e);
        }
        return buffer.toByteArray();
    }

    private void writeInt(int value) {
        try {
            out.writeInt(value);
        } catch (IOException e) {
            throw new IllegalStateException("canonical encoding failed", e);
        }
    }

    private void writeBytesRaw(byte[] bytes) {
        try {
            out.write(bytes);
        } catch (IOException e) {
            throw new IllegalStateException("canonical encoding failed", e);
        }
    }
}
