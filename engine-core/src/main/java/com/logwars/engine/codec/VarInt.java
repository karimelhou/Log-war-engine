package com.logwars.engine.codec;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;

/**
 * Unsigned variable length integer codec using little endian base 128 (LEB128).
 */
public final class VarInt {

    private VarInt() {
    }

    public static void writeUnsigned(long value, OutputStream out) throws IOException {
        while ((value & ~0x7FL) != 0L) {
            out.write((int) ((value & 0x7F) | 0x80));
            value >>>= 7;
        }
        out.write((int) (value & 0x7F));
    }

    public static void writeUnsigned(long value, ByteBuffer buffer) {
        while ((value & ~0x7FL) != 0L) {
            buffer.put((byte) ((value & 0x7F) | 0x80));
            value >>>= 7;
        }
        buffer.put((byte) (value & 0x7F));
    }

    public static long readUnsigned(InputStream in) throws IOException {
        long value = 0;
        int shift = 0;
        int b;
        while (((b = in.read()) != -1)) {
            value |= (long) (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return value;
            }
            shift += 7;
            if (shift > 63) {
                throw new IOException("VarInt too long");
            }
        }
        throw new IOException("Unexpected EOF while reading VarInt");
    }

    public static long readUnsigned(ByteBuffer buffer) {
        long value = 0;
        int shift = 0;
        while (buffer.hasRemaining()) {
            int b = buffer.get() & 0xFF;
            value |= (long) (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return value;
            }
            shift += 7;
            if (shift > 63) {
                throw new IllegalArgumentException("VarInt too long");
            }
        }
        throw new IllegalArgumentException("Unexpected end of buffer while reading VarInt");
    }
}
