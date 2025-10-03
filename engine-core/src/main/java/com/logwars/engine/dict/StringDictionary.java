package com.logwars.engine.dict;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Persistent dictionary for string to integer code mapping.
 */
public final class StringDictionary {

    private final Map<String, Integer> toCode;
    private final List<String> fromCode;

    public StringDictionary() {
        this.toCode = new HashMap<>();
        this.fromCode = new ArrayList<>();
    }

    public int getOrAdd(String value) {
        Integer existing = toCode.get(value);
        if (existing != null) {
            return existing;
        }
        int code = fromCode.size();
        fromCode.add(value);
        toCode.put(value, code);
        return code;
    }

    public int size() {
        return fromCode.size();
    }

    public String getByCode(int code) {
        return fromCode.get(code);
    }

    public Integer getCode(String value) {
        return toCode.get(value);
    }

    public void save(Path dir, String prefix) throws IOException {
        Files.createDirectories(dir);
        Path idx = dir.resolve(prefix + ".idx");
        Path dat = dir.resolve(prefix + ".dat");
        try (OutputStream idxOut = new BufferedOutputStream(Files.newOutputStream(idx));
             OutputStream datOut = new BufferedOutputStream(Files.newOutputStream(dat))) {
            int offset = 0;
            for (String value : fromCode) {
                byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
                idxOut.write(ByteBuffer.allocate(4).putInt(offset).array());
                datOut.write(bytes);
                datOut.write('\n');
                offset += bytes.length + 1;
            }
        }
    }

    public static StringDictionary load(Path dir, String prefix) throws IOException {
        Path idx = dir.resolve(prefix + ".idx");
        Path dat = dir.resolve(prefix + ".dat");
        if (!Files.exists(idx) || !Files.exists(dat)) {
            throw new IOException("Dictionary files missing for prefix " + prefix);
        }
        List<Integer> offsets = new ArrayList<>();
        try (InputStream in = new BufferedInputStream(Files.newInputStream(idx))) {
            byte[] buf = new byte[4];
            while (in.read(buf) == 4) {
                int offset = ByteBuffer.wrap(buf).getInt();
                offsets.add(offset);
            }
        }
        byte[] data = Files.readAllBytes(dat);
        StringDictionary dict = new StringDictionary();
        for (int i = 0; i < offsets.size(); i++) {
            int start = offsets.get(i);
            int end = (i + 1 < offsets.size()) ? offsets.get(i + 1) : data.length;
            if (end > data.length) {
                end = data.length;
            }
            int newline = start;
            while (newline < end && data[newline] != '\n') {
                newline++;
            }
            String value = new String(data, start, newline - start, StandardCharsets.UTF_8);
            dict.getOrAdd(value);
        }
        return dict;
    }

    public void loadFromMemory(List<String> values) {
        toCode.clear();
        fromCode.clear();
        for (String v : values) {
            toCode.put(v, fromCode.size());
            fromCode.add(v);
        }
    }
}
