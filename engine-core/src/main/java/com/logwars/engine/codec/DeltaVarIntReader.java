package com.logwars.engine.codec;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads delta-varint encoded monotonic sequences.
 */
public final class DeltaVarIntReader {

    private DeltaVarIntReader() {
    }

    public static List<Long> readLongs(InputStream in, int count) throws IOException {
        List<Long> values = new ArrayList<>(count);
        long prev = 0;
        for (int i = 0; i < count; i++) {
            long delta = VarInt.readUnsigned(in);
            if (i == 0) {
                values.add(delta);
                prev = delta;
            } else {
                prev += delta;
                values.add(prev);
            }
        }
        return values;
    }

    public static List<Integer> readPositions(InputStream in, int count) throws IOException {
        List<Integer> values = new ArrayList<>(count);
        int prev = 0;
        for (int i = 0; i < count; i++) {
            long delta = VarInt.readUnsigned(in);
            if (delta > Integer.MAX_VALUE) {
                throw new IOException("Position delta overflow");
            }
            if (i == 0) {
                prev = (int) delta;
            } else {
                prev += (int) delta;
            }
            values.add(prev);
        }
        return values;
    }

    public static List<Integer> readPositions(ByteBuffer buffer, int count) {
        List<Integer> values = new ArrayList<>(count);
        int prev = 0;
        for (int i = 0; i < count; i++) {
            long delta = VarInt.readUnsigned(buffer);
            if (delta > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("Position delta overflow");
            }
            if (i == 0) {
                prev = (int) delta;
            } else {
                prev += (int) delta;
            }
            values.add(prev);
        }
        return values;
    }
}
