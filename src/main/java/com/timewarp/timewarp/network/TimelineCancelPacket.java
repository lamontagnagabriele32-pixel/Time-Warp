package com.timewarp.timewarp.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class TimelineCancelPacket {
    public TimelineCancelPacket() {
    }

    public TimelineCancelPacket(FriendlyByteBuf buf) {
    }

    public static void encode(TimelineCancelPacket pkt, FriendlyByteBuf buf) {
    }

    public static void handle(TimelineCancelPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;

            com.timewarp.timewarp.enchantment.TimeWarpEnchantment.cancelTimelineRewind(player);
        });
        ctx.setPacketHandled(true);
    }
}
