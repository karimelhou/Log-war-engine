package com.logwars.engine.index;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class BlockMetadata {
    @JsonProperty("blockId")
    private String blockId;
    @JsonProperty("t_min")
    private long minTimestamp;
    @JsonProperty("t_max")
    private long maxTimestamp;
    @JsonProperty("n_rows")
    private int rowCount;
    @JsonProperty("offsets")
    private List<Integer> offsets;

    public BlockMetadata() {
    }

    public BlockMetadata(String blockId, long minTimestamp, long maxTimestamp, int rowCount, List<Integer> offsets) {
        this.blockId = blockId;
        this.minTimestamp = minTimestamp;
        this.maxTimestamp = maxTimestamp;
        this.rowCount = rowCount;
        this.offsets = offsets;
    }

    public String getBlockId() {
        return blockId;
    }

    public long getMinTimestamp() {
        return minTimestamp;
    }

    public long getMaxTimestamp() {
        return maxTimestamp;
    }

    public int getRowCount() {
        return rowCount;
    }

    public List<Integer> getOffsets() {
        return offsets;
    }

    public boolean overlaps(long t1, long t2) {
        return maxTimestamp >= t1 && minTimestamp <= t2;
    }

    public boolean fullyCovered(long t1, long t2) {
        return minTimestamp >= t1 && maxTimestamp <= t2;
    }
}
