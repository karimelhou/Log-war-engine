package com.logwars.engine.util;

import java.util.List;

public final class BinarySearch {
    private BinarySearch() {
    }

    public static int lowerBound(List<Long> values, long target) {
        int low = 0;
        int high = values.size();
        while (low < high) {
            int mid = (low + high) >>> 1;
            long v = values.get(mid);
            if (v < target) {
                low = mid + 1;
            } else {
                high = mid;
            }
        }
        return low;
    }

    public static int upperBound(List<Long> values, long target) {
        int low = 0;
        int high = values.size();
        while (low < high) {
            int mid = (low + high) >>> 1;
            long v = values.get(mid);
            if (v <= target) {
                low = mid + 1;
            } else {
                high = mid;
            }
        }
        return low;
    }
}
