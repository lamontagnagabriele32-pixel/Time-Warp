package com.timewarp.timewarp.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public class TimelineDataPacket {
    public static final int MAX_ENTRIES = 1000;
    private final UUID playerId;
    private final List<SnapshotEntry> snapshots;

    public TimelineDataPacket(UUID playerId, List<SnapshotEntry> snapshots) {
        this.playerId = playerId;
        this.snapshots = snapshots;
    }

    public TimelineDataPacket(FriendlyByteBuf buf) {
        this.playerId = buf.readUUID();
        this.snapshots = new ArrayList<>();
        int count = buf.readInt();
        if (count < 0 || count > MAX_ENTRIES) throw new IllegalArgumentException("Invalid Time Warp timeline size");
        for (int i = 0; i < count; i++) {
            snapshots.add(new SnapshotEntry(buf));
        }
    }

    public static void encode(TimelineDataPacket pkt, FriendlyByteBuf buf) {
        buf.writeUUID(pkt.playerId);
        buf.writeInt(pkt.snapshots.size());
        for (SnapshotEntry entry : pkt.snapshots) {
            entry.write(buf);
        }
    }

    public static void handle(TimelineDataPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.timewarp.timewarp.client.TimelineClientHandler.open(pkt.playerId, pkt.snapshots)));
        ctx.setPacketHandled(true);
    }

    public static class SnapshotEntry {
        /** Slot layout, matching TimeWarpEnchantment.SavedState#inventory: 0-35 = main+hotbar, 36-39 = armor (head..feet), 40 = offhand. */
        public static final int INVENTORY_SIZE = 41;

        public final long timestamp;
        public final double x, y, z;
        public final float yaw, pitch;
        public final float health;
        public final int foodLevel;
        public final float saturation;
        public final int expLevel;
        public final float expProgress;
        public final int selectedSlot;
        public final ResourceLocation dimension;
        public final String worldKey;
        public final long dayTime;
        public final long realTimeMillis;
        public final ItemStack[] inventory;

        public SnapshotEntry(long timestamp, double x, double y, double z, float yaw, float pitch,
                           float health, int foodLevel, float saturation, int expLevel, float expProgress,
                           int selectedSlot, ResourceLocation dimension, String worldKey, long dayTime,
                           long realTimeMillis, ItemStack[] inventory) {
            this.timestamp = timestamp;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
            this.health = health;
            this.foodLevel = foodLevel;
            this.saturation = saturation;
            this.expLevel = expLevel;
            this.expProgress = expProgress;
            this.selectedSlot = selectedSlot;
            this.dimension = dimension;
            this.worldKey = worldKey;
            this.dayTime = dayTime;
            this.realTimeMillis = realTimeMillis;
            ItemStack[] inv = new ItemStack[INVENTORY_SIZE];
            for (int i = 0; i < INVENTORY_SIZE; i++) {
                ItemStack src = (inventory != null && i < inventory.length) ? inventory[i] : null;
                inv[i] = src == null ? ItemStack.EMPTY : src;
            }
            this.inventory = inv;
        }

        public SnapshotEntry(FriendlyByteBuf buf) {
            this.timestamp = buf.readLong();
            this.x = buf.readDouble();
            this.y = buf.readDouble();
            this.z = buf.readDouble();
            this.yaw = buf.readFloat();
            this.pitch = buf.readFloat();
            this.health = buf.readFloat();
            this.foodLevel = buf.readInt();
            this.saturation = buf.readFloat();
            this.expLevel = buf.readInt();
            this.expProgress = buf.readFloat();
            this.selectedSlot = buf.readInt();
            this.dimension = ResourceLocation.parse(buf.readUtf());
            this.worldKey = buf.readUtf();
            this.dayTime = buf.readLong();
            this.realTimeMillis = buf.readLong();
            this.inventory = new ItemStack[INVENTORY_SIZE];
            for (int i = 0; i < INVENTORY_SIZE; i++) {
                this.inventory[i] = buf.readItem();
            }
        }

        public void write(FriendlyByteBuf buf) {
            buf.writeLong(timestamp);
            buf.writeDouble(x);
            buf.writeDouble(y);
            buf.writeDouble(z);
            buf.writeFloat(yaw);
            buf.writeFloat(pitch);
            buf.writeFloat(health);
            buf.writeInt(foodLevel);
            buf.writeFloat(saturation);
            buf.writeInt(expLevel);
            buf.writeFloat(expProgress);
            buf.writeInt(selectedSlot);
            buf.writeUtf(dimension.toString());
            buf.writeUtf(worldKey);
            buf.writeLong(dayTime);
            buf.writeLong(realTimeMillis);
            for (int i = 0; i < INVENTORY_SIZE; i++) {
                buf.writeItem(inventory[i] == null ? ItemStack.EMPTY : inventory[i]);
            }
        }
    }
}
