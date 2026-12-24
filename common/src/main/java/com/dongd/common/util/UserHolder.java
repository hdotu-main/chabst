package com.dongd.common.util;

import java.util.HashMap;
import java.util.Map;

public class UserHolder {

    private static final ThreadLocal<Map<String, Object>> THREAD_LOCAL = new ThreadLocal<>();

    public static void setUserId(Long userId) {
        Map<String, Object> map = THREAD_LOCAL.get();
        if (map == null) map = new HashMap<>();
        map.put("userId", userId);
        THREAD_LOCAL.set(map);
    }

    public static Long getUserId() {
        Map<String, Object> map = THREAD_LOCAL.get();
        if (map == null) return null;
        Object userId = map.get("userId");
        if (userId == null) return null;
        return Long.parseLong(userId.toString());
    }

    public static void setUserType(String userType) {
        Map<String, Object> map = THREAD_LOCAL.get();
        if (map == null) map = new HashMap<>();
        map.put("userType", userType);
        THREAD_LOCAL.set(map);
    }

    public static String getUserType() {
        Map<String, Object> map = THREAD_LOCAL.get();
        if (map == null) return null;
        Object userType = map.get("userType");
        if (userType == null) return null;
        return userType.toString();
    }

    public static void remove() {
        THREAD_LOCAL.remove();
    }

    /**
     * 获取角色类型：0-用户，1-客服
     */
    public static Integer getRoleType() {
        String userType = getUserType();
        if ("USER".equals(userType)) {
            return 0;
        } else if ("ADMIN".equals(userType)) {
            return 1;
        }
        return 0;
    }
}
