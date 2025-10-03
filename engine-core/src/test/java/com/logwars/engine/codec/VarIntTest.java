package com.logwars.engine.codec;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VarIntTest {

    @Test
    void roundTripRandomValues() throws Exception {
        Random random = new Random(42);
        for (int i = 0; i < 1000; i++) {
            long value = Math.abs(random.nextLong() >>> 1);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            VarInt.writeUnsigned(value, out);
            ByteArrayInputStream in = new ByteArrayInputStream(out.toByteArray());
            long decoded = VarInt.readUnsigned(in);
            assertEquals(value, decoded);
        }
    }
}
