package com.timewarp.timewarp;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TimeWarpSavedData extends SavedData {
    private final Map<UUID, Long> cooldownEnds = new HashMap<>();

    public TimeWarpSavedData() {}

    public static TimeWarpSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TimeWarpSavedData::load, TimeWarpSavedData::new, "timewarp_cooldowns");
    }

    public static TimeWarpSavedData load(CompoundTag tag) {
        TimeWarpSavedData data = new TimeWarpSavedData();
        if (tag.contains("Cooldowns")) {
            CompoundTag map = tag.getCompound("Cooldowns");
            for (String key : map.getAllKeys()) {
                try {
                    UUID id = UUID.fromString(key);
                    long end = map.getLong(key);
                    data.cooldownEnds.put(id, end);
                } catch (Exception ignored) { }
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag map = new CompoundTag();
        for (Map.Entry<UUID, Long> e : cooldownEnds.entrySet()) {
            map.putLong(e.getKey().toString(), e.getValue());
        }
        tag.put("Cooldowns", map);
        return tag;
    }

    public void putCooldown(UUID id, long endTick) {
        cooldownEnds.put(id, endTick);
        setDirty();
    }

    public long getCooldown(UUID id) {
        return cooldownEnds.getOrDefault(id, 0L);
    }

    public void removeCooldown(UUID id) {
        if (cooldownEnds.remove(id) != null) setDirty();
    }
}
