package com.logwars.engine.index;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class IndexDirectory {
    private final Path root;
    private final List<BlockMetadata> blocks;
    private final ObjectMapper mapper = new ObjectMapper();

    public IndexDirectory(Path root) throws IOException {
        this.root = root;
        this.blocks = new ArrayList<>();
        load();
    }

    public Path getRoot() {
        return root;
    }

    public List<BlockMetadata> getBlocks() {
        return blocks;
    }

    private void load() throws IOException {
        Path blocksDir = root.resolve("blocks");
        if (!Files.exists(blocksDir)) {
            throw new IOException("Missing blocks directory in index: " + blocksDir);
        }
        try (var stream = Files.list(blocksDir)) {
            stream.filter(Files::isDirectory).forEach(dir -> {
                Path metaPath = dir.resolve("meta.json");
                if (Files.exists(metaPath)) {
                    try {
                        BlockMetadata bm = mapper.readValue(metaPath.toFile(), BlockMetadata.class);
                        blocks.add(bm);
                    } catch (IOException e) {
                        throw new RuntimeException("Failed to read metadata from " + metaPath, e);
                    }
                }
            });
        }
        blocks.sort((a, b) -> Long.compare(a.getMinTimestamp(), b.getMinTimestamp()));
    }

    public Path resolveBlock(BlockMetadata metadata) {
        return root.resolve("blocks").resolve(metadata.getBlockId());
    }
}
