package com.timewarp.timewarp;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unified cooldown manager for TimeWarp mod systems.
 * Handles cooldowns for TimeWarp, Recall, and Area Ability.
 */
public class CooldownManager {
    
    private static final Map<String, Long> COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<String, Long> COOLDOWN_DURATIONS = new ConcurrentHashMap<>();
    
    // Cooldown types
    public static final String TIME_WARP = "timewarp";
    public static final String RECALL = "recall";
    public static final String AREA_ABILITY = "area_ability";
    
    /**
     * Get cooldown key for a player and type
     */
    private static String getKey(UUID playerId, String type) {
        return type + "_" + playerId.toString();
    }
    
    /**
     * Get cooldown key with world identifier
     */
    private static String getKey(UUID playerId, String type, String worldKey) {
        return type + "_" + playerId.toString() + "_" + worldKey;
    }
    
    /**
     * Check if a cooldown is active for a player
     */
    public static boolean isOnCooldown(UUID playerId, String type) {
        String key = getKey(playerId, type);
        Long endTime = COOLDOWNS.get(key);
        if (endTime == null) return false;
        return System.currentTimeMillis() < endTime;
    }
    
    /**
     * Check if a cooldown is active for a player in a specific world
     */
    public static boolean isOnCooldown(UUID playerId, String type, String worldKey) {
        String key = getKey(playerId, type, worldKey);
        Long endTime = COOLDOWNS.get(key);
        if (endTime == null) return false;
        return System.currentTimeMillis() < endTime;
    }
    
    /**
     * Get remaining cooldown time in milliseconds
     */
    public static long getRemainingCooldown(UUID playerId, String type) {
        String key = getKey(playerId, type);
        Long endTime = COOLDOWNS.get(key);
        if (endTime == null) return 0;
        long remaining = endTime - System.currentTimeMillis();
        return Math.max(0, remaining);
    }
    
    /**
     * Get remaining cooldown time in milliseconds for a specific world
     */
    public static long getRemainingCooldown(UUID playerId, String type, String worldKey) {
        String key = getKey(playerId, type, worldKey);
        Long endTime = COOLDOWNS.get(key);
        if (endTime == null) return 0;
        long remaining = endTime - System.currentTimeMillis();
        return Math.max(0, remaining);
    }
    
    /**
     * Start a cooldown for a player
     * @param playerId Player UUID
     * @param type Cooldown type
     * @param durationMs Duration in milliseconds
     */
    public static void startCooldown(UUID playerId, String type, long durationMs) {
        String key = getKey(playerId, type);
        long endTime = System.currentTimeMillis() + durationMs;
        COOLDOWNS.put(key, endTime);
        COOLDOWN_DURATIONS.put(key, durationMs);
    }
    
    /**
     * Start a cooldown for a player in a specific world
     * @param playerId Player UUID
     * @param type Cooldown type
     * @param worldKey World identifier
     * @param durationMs Duration in milliseconds
     */
    public static void startCooldown(UUID playerId, String type, String worldKey, long durationMs) {
        String key = getKey(playerId, type, worldKey);
        long endTime = System.currentTimeMillis() + durationMs;
        COOLDOWNS.put(key, endTime);
        COOLDOWN_DURATIONS.put(key, durationMs);
    }
    
    /**
     * Clear cooldown for a player
     */
    public static void clearCooldown(UUID playerId, String type) {
        String key = getKey(playerId, type);
        COOLDOWNS.remove(key);
        COOLDOWN_DURATIONS.remove(key);
    }
    
    /**
     * Clear cooldown for a player in a specific world
     */
    public static void clearCooldown(UUID playerId, String type, String worldKey) {
        String key = getKey(playerId, type, worldKey);
        COOLDOWNS.remove(key);
        COOLDOWN_DURATIONS.remove(key);
    }
    
    /**
     * Clear all cooldowns for a player
     */
    public static void clearAllCooldowns(UUID playerId) {
        Iterator<Map.Entry<String, Long>> it = COOLDOWNS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Long> entry = it.next();
            if (entry.getKey().contains(playerId.toString())) {
                it.remove();
                COOLDOWN_DURATIONS.remove(entry.getKey());
            }
        }
    }
    
    /**
     * Clear all cooldowns (e.g., on server restart)
     */
    public static void clearAllCooldowns() {
        COOLDOWNS.clear();
        COOLDOWN_DURATIONS.clear();
    }
    
    /**
     * Clean up expired cooldowns (call periodically)
     */
    public static void cleanupExpiredCooldowns() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, Long>> it = COOLDOWNS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Long> entry = it.next();
            if (entry.getValue() < now) {
                it.remove();
                COOLDOWN_DURATIONS.remove(entry.getKey());
            }
        }
    }
    
    /**
     * Get cooldown duration in milliseconds
     */
    public static long getCooldownDuration(UUID playerId, String type) {
        String key = getKey(playerId, type);
        Long duration = COOLDOWN_DURATIONS.get(key);
        return duration != null ? duration : 0;
    }
    
    /**
     * Get cooldown duration in milliseconds for a specific world
     */
    public static long getCooldownDuration(UUID playerId, String type, String worldKey) {
        String key = getKey(playerId, type, worldKey);
        Long duration = COOLDOWN_DURATIONS.get(key);
        return duration != null ? duration : 0;
    }
}
