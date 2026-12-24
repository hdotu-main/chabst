package com.dongd.common.util;

import java.util.HashMap;
import java.util.Map;

public class LocalCache {

    private static final Map<Long, String> CACHE = new HashMap<>();

    public static void put(Long userId, String fileName) {
        CACHE.put(userId, fileName);
    }

    public static String get(Long userId) {
        return CACHE.get(userId);
    }

    public static void remove(Long userId) {
        CACHE.remove(userId);
    }

    public static void clear() {
        CACHE.clear();
    }

    public static boolean containsKey(Long userId) {
        return CACHE.containsKey(userId);
    }

    public static boolean containsValue(String fileName) {
        return CACHE.containsValue(fileName);
    }
}
