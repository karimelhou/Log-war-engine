package com.logwars.engine.codec;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

/**
 * Writes a monotonically increasing sequence using delta varint coding.
 */
public final class DeltaVarIntWriter {

    private DeltaVarIntWriter() {
    }

    public static void writeLongs(List<Long> values, OutputStream out) throws IOException {
        long prev = 0;
        boolean first = true;
        for (long v : values) {
            if (first) {
                VarInt.writeUnsigned(v, out);
                first = false;
            } else {
                long delta = v - prev;
                if (delta < 0) {
                    throw new IllegalArgumentException("Values must be non-decreasing");
                }
                VarInt.writeUnsigned(delta, out);
            }
            prev = v;
        }
    }

    public static void writePositions(List<Integer> positions, OutputStream out) throws IOException {
        int prev = 0;
        boolean first = true;
        for (int pos : positions) {
            if (first) {
                VarInt.writeUnsigned(pos, out);
                first = false;
            } else {
                int delta = pos - prev;
                if (delta < 0) {
                    throw new IllegalArgumentException("Positions must be sorted");
                }
                VarInt.writeUnsigned(delta, out);
            }
            prev = pos;
        }
    }
}
