package com.ecotwins.security.crypto;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecureRandomProviderTest {

    private final SecureRandomProvider provider = new SecureRandomProvider();

    @Test
    void requestedLengthsAreExact() {
        assertEquals(0, provider.randomBytes(0).length);
        assertEquals(1, provider.randomBytes(1).length);
        assertEquals(12, provider.randomBytes(12).length);
        assertEquals(32, provider.randomBytes(32).length);
        assertEquals(256, provider.randomBytes(256).length);
    }

    @Test
    void negativeLengthRejected() {
        assertThrows(IllegalArgumentException.class, () -> provider.randomBytes(-1));
    }

    @Test
    void randomOutputsDiffer() {
        byte[] a = provider.randomBytes(32);
        byte[] b = provider.randomBytes(32);
        assertFalse(java.util.Arrays.equals(a, b));
    }

    @Test
    void randomIdIsUuidStringAndUnique() {
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            String id = provider.randomId();
            assertNotNull(id);
            // UUID string form 8-4-4-4-12
            assertTrue(id.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"));
            ids.add(id);
        }
        assertEquals(1000, ids.size());
    }
}
