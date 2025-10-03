package com.logwars.engine.build;

import com.clearspring.analytics.stream.cardinality.HyperLogLog;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.logwars.engine.codec.VarInt;
import com.logwars.engine.index.BlockMetadata;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BlockWriter {

    private final ObjectMapper mapper = new ObjectMapper();
    private final int hllPrecision;

    public BlockWriter(int hllPrecision) {
        this.hllPrecision = hllPrecision;
    }

    public BlockMetadata writeBlock(Path blockDir, String blockId, List<Row> rows) throws IOException {
        Files.createDirectories(blockDir);
        rows.sort(Comparator.comparingLong(r -> r.timestamp));
        List<Long> timestamps = new ArrayList<>(rows.size());
        int[] users = new int[rows.size()];
        int[] actions = new int[rows.size()];
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            timestamps.add(row.timestamp);
            users[i] = row.userCode;
            actions[i] = row.actionCode;
        }
        long tMin = timestamps.get(0);
        long tMax = timestamps.get(timestamps.size() - 1);

        ByteArrayOutputStream tsOut = new ByteArrayOutputStream();
        long prev = 0;
        for (int i = 0; i < timestamps.size(); i++) {
            long ts = timestamps.get(i);
            if (i == 0) {
                VarInt.writeUnsigned(ts, tsOut);
            } else {
                VarInt.writeUnsigned(ts - prev, tsOut);
            }
            prev = ts;
        }
        Files.write(blockDir.resolve("ts.bin"), tsOut.toByteArray());

        ByteBuffer userBuffer = ByteBuffer.allocate(users.length * Integer.BYTES);
        for (int user : users) {
            userBuffer.putInt(user);
        }
        Files.write(blockDir.resolve("user.bin"), userBuffer.array());

        ByteBuffer actionBuffer = ByteBuffer.allocate(actions.length * Integer.BYTES);
        for (int action : actions) {
            actionBuffer.putInt(action);
        }
        Files.write(blockDir.resolve("action.bin"), actionBuffer.array());

        HyperLogLog hll = new HyperLogLog(hllPrecision);
        for (int user : users) {
            hll.offer(user);
        }
        Files.write(blockDir.resolve("users.hll"), hll.getBytes());

        Map<Integer, Integer> actionCounts = new HashMap<>();
        for (int action : actions) {
            actionCounts.merge(action, 1, Integer::sum);
        }
        List<Map.Entry<Integer, Integer>> sorted = new ArrayList<>(actionCounts.entrySet());
        sorted.sort(Map.Entry.comparingByKey());
        ByteBuffer countsBuffer = ByteBuffer.allocate(sorted.size() * 8);
        for (Map.Entry<Integer, Integer> entry : sorted) {
            countsBuffer.putInt(entry.getKey());
            countsBuffer.putInt(entry.getValue());
        }
        Files.write(blockDir.resolve("action_counts.sparse"), countsBuffer.array());

        Map<Integer, List<Integer>> userPositions = new HashMap<>();
        for (int i = 0; i < users.length; i++) {
            userPositions.computeIfAbsent(users[i], k -> new ArrayList<>()).add(i);
        }
        ByteArrayOutputStream posOut = new ByteArrayOutputStream();
        ByteBuffer header = ByteBuffer.allocate(4);
        header.putInt(userPositions.size());
        posOut.write(header.array());
        List<Integer> codes = new ArrayList<>(userPositions.keySet());
        Collections.sort(codes);
        for (Integer code : codes) {
            List<Integer> positions = userPositions.get(code);
            ByteBuffer entryHeader = ByteBuffer.allocate(8);
            entryHeader.putInt(code);
            entryHeader.putInt(positions.size());
            posOut.write(entryHeader.array());
            int prevPos = 0;
            for (int i = 0; i < positions.size(); i++) {
                int pos = positions.get(i);
                if (i == 0) {
                    VarInt.writeUnsigned(pos, posOut);
                } else {
                    VarInt.writeUnsigned(pos - prevPos, posOut);
                }
                prevPos = pos;
            }
        }
        Files.write(blockDir.resolve("user_pos.idx"), posOut.toByteArray());

        List<Integer> offsets = List.of(tsOut.size(), userBuffer.capacity(), actionBuffer.capacity());
        BlockMetadata meta = new BlockMetadata(blockId, tMin, tMax, rows.size(), offsets);
        mapper.writerWithDefaultPrettyPrinter().writeValue(blockDir.resolve("meta.json").toFile(), meta);
        return meta;
    }

    public record Row(long timestamp, int userCode, int actionCode) {
    }
}
