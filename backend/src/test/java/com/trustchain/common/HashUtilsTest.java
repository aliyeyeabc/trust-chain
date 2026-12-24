package com.trustchain.common;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class HashUtilsTest {

    @Test
    void sha256IsStableAndSensitive() {
        String first = HashUtils.sha256Hex(new ByteArrayInputStream("trust-chain".getBytes(StandardCharsets.UTF_8)));
        String second = HashUtils.sha256Hex(new ByteArrayInputStream("trust-chain".getBytes(StandardCharsets.UTF_8)));
        String changed = HashUtils.sha256Hex(new ByteArrayInputStream("trust-chaio".getBytes(StandardCharsets.UTF_8)));

        assertEquals(64, first.length());
        assertEquals(first, second);
        assertNotEquals(first, changed);
    }
}
