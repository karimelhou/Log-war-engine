package com.logwars.engine.build;

import com.clearspring.analytics.stream.cardinality.HyperLogLog;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.logwars.engine.dict.StringDictionary;
import com.logwars.engine.index.BlockMetadata;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CsvIndexer {

    private final Path csvPath;
    private final Path indexDir;
    private final int blockSize;
    private final int hllPrecision;

    public CsvIndexer(Path csvPath, Path indexDir, int blockSize, int hllPrecision) {
        this.csvPath = csvPath;
        this.indexDir = indexDir;
        this.blockSize = blockSize;
        this.hllPrecision = hllPrecision;
    }

    public void build() throws IOException {
        Files.createDirectories(indexDir);
        Path blocksDir = indexDir.resolve("blocks");
        Files.createDirectories(blocksDir);
        StringDictionary userDict = new StringDictionary();
        StringDictionary actionDict = new StringDictionary();
        List<BlockWriter.Row> buffer = new ArrayList<>(blockSize);
        BlockWriter writer = new BlockWriter(hllPrecision);
        List<BlockMetadata> metas = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(csvPath)) {
            String line;
            boolean firstLine = true;
            int blockId = 0;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) {
                    continue;
                }
                if (firstLine && line.startsWith("timestamp,")) {
                    firstLine = false;
                    continue;
                }
                firstLine = false;
                String[] parts = line.split(",");
                if (parts.length != 3) {
                    throw new IOException("Invalid CSV row: " + line);
                }
                long timestamp = parseTimestamp(parts[0].trim(), line);
                String user = parts[1].trim();
                String action = parts[2].trim();
                if (user.isEmpty() || action.isEmpty()) {
                    throw new IOException("Empty userId/actionId in row: " + line);
                }
                int userCode = userDict.getOrAdd(user);
                int actionCode = actionDict.getOrAdd(action);
                buffer.add(new BlockWriter.Row(timestamp, userCode, actionCode));
                if (buffer.size() >= blockSize) {
                    Path blockPath = blocksDir.resolve(String.format("block_%05d", blockId));
                    metas.add(writer.writeBlock(blockPath, String.format("block_%05d", blockId), buffer));
                    buffer.clear();
                    blockId++;
                }
            }
            if (!buffer.isEmpty()) {
                Path blockPath = blocksDir.resolve(String.format("block_%05d", blockId));
                metas.add(writer.writeBlock(blockPath, String.format("block_%05d", blockId), buffer));
                buffer.clear();
            }
        }

        Path dictDir = indexDir.resolve("dict");
        userDict.save(dictDir, "users");
        actionDict.save(dictDir, "actions");

        ObjectMapper mapper = new ObjectMapper();
        Path manifest = indexDir.resolve("manifest.json");
        mapper.writerWithDefaultPrettyPrinter().writeValue(manifest.toFile(), metas);
    }

    private static long parseTimestamp(String ts, String line) throws IOException {
        try {
            return Long.parseLong(ts);
        } catch (NumberFormatException e) {
            throw new IOException("Invalid timestamp in row: " + line);
        }
    }
}
