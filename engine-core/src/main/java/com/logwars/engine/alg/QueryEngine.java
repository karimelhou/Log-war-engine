package com.logwars.engine.alg;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.logwars.engine.index.BlockMetadata;
import com.logwars.engine.index.BlockReader;
import com.logwars.engine.index.IndexContext;
import com.logwars.engine.util.BinarySearch;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class QueryEngine {

    private final ObjectMapper mapper = new ObjectMapper();
    private final IndexContext context;

    public QueryEngine(IndexContext context) {
        this.context = context;
    }

    public long countDistinctUsers(long t1, long t2) throws IOException {
        IntOpenHashSet users = new IntOpenHashSet();
        for (BlockMetadata meta : context.getDirectory().getBlocks()) {
            if (!meta.overlaps(t1, t2)) {
                continue;
            }
            Path blockPath = context.getDirectory().resolveBlock(meta);
            try (BlockReader reader = new BlockReader(blockPath, meta)) {
                List<Long> timestamps = reader.readTimestamps();
                int start = BinarySearch.lowerBound(timestamps, t1);
                int end = BinarySearch.upperBound(timestamps, t2);
                if (start >= end) {
                    continue;
                }
                int[] usersArr = reader.readUserCodes();
                for (int i = start; i < end; i++) {
                    users.add(usersArr[i]);
                }
            }
        }
        return users.size();
    }

    public String topKActions(long t1, long t2, int k) throws IOException {
        Int2LongOpenHashMap counts = new Int2LongOpenHashMap();
        for (BlockMetadata meta : context.getDirectory().getBlocks()) {
            if (!meta.overlaps(t1, t2)) {
                continue;
            }
            Path blockPath = context.getDirectory().resolveBlock(meta);
            try (BlockReader reader = new BlockReader(blockPath, meta)) {
                List<Long> timestamps = reader.readTimestamps();
                int start = BinarySearch.lowerBound(timestamps, t1);
                int end = BinarySearch.upperBound(timestamps, t2);
                if (start >= end) {
                    continue;
                }
                int[] actions = reader.readActionCodes();
                for (int i = start; i < end; i++) {
                    counts.addTo(actions[i], 1);
                }
            }
        }
        List<ActionCount> temp = new ArrayList<>();
        counts.int2LongEntrySet().fastForEach(e -> temp.add(new ActionCount(
                context.getActionDictionary().getByCode(e.getIntKey()),
                e.getLongValue())));
        temp.sort(Comparator.comparingLong(ActionCount::count).reversed()
                .thenComparing(ActionCount::actionId));
        List<ActionCount> result = temp.size() > k ? new ArrayList<>(temp.subList(0, k)) : temp;
        try {
            return mapper.writeValueAsString(result);
        } catch (JsonProcessingException e) {
            throw new IOException("Failed to serialize topK result", e);
        }
    }

    public long countUserAction(String userId, String actionId, long t1, long t2) throws IOException {
        Integer userCode = context.getUserDictionary().getCode(userId);
        if (userCode == null) {
            return 0L;
        }
        Integer actionCode = context.getActionDictionary().getCode(actionId);
        if (actionCode == null) {
            return 0L;
        }
        long total = 0;
        for (BlockMetadata meta : context.getDirectory().getBlocks()) {
            if (!meta.overlaps(t1, t2)) {
                continue;
            }
            Path blockPath = context.getDirectory().resolveBlock(meta);
            try (BlockReader reader = new BlockReader(blockPath, meta)) {
                List<Long> timestamps = reader.readTimestamps();
                int start = BinarySearch.lowerBound(timestamps, t1);
                int end = BinarySearch.upperBound(timestamps, t2);
                if (start >= end) {
                    continue;
                }
                int[] users = reader.readUserCodes();
                int[] actions = reader.readActionCodes();
                for (int i = start; i < end; i++) {
                    if (users[i] == userCode && actions[i] == actionCode) {
                        total++;
                    }
                }
            }
        }
        return total;
    }

    public record ActionCount(String actionId, long count) {
    }
}
