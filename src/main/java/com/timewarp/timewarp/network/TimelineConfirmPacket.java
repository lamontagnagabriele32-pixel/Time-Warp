package com.timewarp.timewarp.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Sent by the client when the player presses "Confirm Rewind" in the TimeWarp Timeline GUI.
 * Carries the timestamp (server game tick, {@code SnapshotEntry#timestamp}) of the chosen moment.
 * The server locates the matching snapshot and performs the actual rewind; if it can no longer
 * be found, the fatal hit that opened the Timeline GUI is finally applied.
 */
public final class TimelineConfirmPacket {
    private final long timestamp;

    public TimelineConfirmPacket(long timestamp) {
        this.timestamp = timestamp;
    }

    public TimelineConfirmPacket(FriendlyByteBuf buf) {
        this.timestamp = buf.readLong();
    }

    public static void encode(TimelineConfirmPacket pkt, FriendlyByteBuf buf) {
        buf.writeLong(pkt.timestamp);
    }

    public static void handle(TimelineConfirmPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            com.timewarp.timewarp.enchantment.TimeWarpEnchantment.confirmTimelineRewind(player, pkt.timestamp);
        });
        ctx.setPacketHandled(true);
    }
}
