package com.timewarp.timewarp;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public interface ITimeWarp {
    void tick(ServerPlayer player);
    void rewind(ServerPlayer player);
    boolean hasFullTimeWarpArmor(ServerPlayer player);
    CompoundTag serializeNBT();
    void deserializeNBT(CompoundTag nbt);
}
