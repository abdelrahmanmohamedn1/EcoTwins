package com.ecotwins.security.crypto;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CanonicalEncoderTest {

    @Test
    void identicalFieldSequencesProduceIdenticalBytes() {
        byte[] a = new CanonicalEncoder().addString("x").addLong(5).addBytes(new byte[]{1, 2}).addString("y").toByteArray();
        byte[] b = new CanonicalEncoder().addString("x").addLong(5).addBytes(new byte[]{1, 2}).addString("y").toByteArray();
        assertArrayEquals(a, b);
    }

    @Test
    void fieldBoundariesPreventAmbiguity() {
        byte[] a = new CanonicalEncoder().addString("ab").addString("c").toByteArray();
        byte[] b = new CanonicalEncoder().addString("a").addString("bc").toByteArray();
        assertFalse(java.util.Arrays.equals(a, b));

        byte[] c = new CanonicalEncoder().addString("a").addString("b").toByteArray();
        byte[] d = new CanonicalEncoder().addString("ab").toByteArray();
        assertFalse(java.util.Arrays.equals(c, d));
    }

    @Test
    void stringLengthPrefixIsFourByteBigEndian() {
        byte[] out = new CanonicalEncoder().addString("hi").toByteArray();
        // 4-byte length=2 then 'h','i'
        assertArrayEquals(new byte[]{0, 0, 0, 2, 'h', 'i'}, out);
    }

    @Test
    void utf8StringsLengthPrefixedByByteLengthNotCharCount() {
        String s = "é"; // 2 bytes in UTF-8
        byte[] out = new CanonicalEncoder().addString(s).toByteArray();
        assertEquals(4 + 2, out.length);
        assertEquals(2, ByteBuffer.wrap(out, 0, 4).order(ByteOrder.BIG_ENDIAN).getInt());
        assertArrayEquals(s.getBytes(StandardCharsets.UTF_8), java.util.Arrays.copyOfRange(out, 4, 6));
    }

    @Test
    void longIsEightByteBigEndian() {
        byte[] out = new CanonicalEncoder().addLong(1L).toByteArray();
        assertEquals(8, out.length);
        assertArrayEquals(new byte[]{0, 0, 0, 0, 0, 0, 0, 1}, out);
        byte[] neg = new CanonicalEncoder().addLong(-1L).toByteArray();
        assertArrayEquals(new byte[]{(byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF}, neg);
    }

    @Test
    void rawBytesLengthPrefixed() {
        byte[] out = new CanonicalEncoder().addBytes(new byte[]{9, 8, 7}).toByteArray();
        assertArrayEquals(new byte[]{0, 0, 0, 3, 9, 8, 7}, out);
    }

    @Test
    void nullsRejected() {
        assertThrows(NullPointerException.class, () -> new CanonicalEncoder().addString(null));
        assertThrows(NullPointerException.class, () -> new CanonicalEncoder().addBytes(null));
    }

    @Test
    void orderMatters() {
        byte[] a = new CanonicalEncoder().addString("a").addString("b").toByteArray();
        byte[] b = new CanonicalEncoder().addString("b").addString("a").toByteArray();
        assertFalse(java.util.Arrays.equals(a, b));
    }
}
