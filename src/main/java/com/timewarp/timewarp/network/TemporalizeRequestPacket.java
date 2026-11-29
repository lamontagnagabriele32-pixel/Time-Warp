package com.timewarp.timewarp.network;

import com.timewarp.timewarp.menu.TemporalForgeMenu;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Requests a craft in the sender's currently open Temporal Forge menu. */
public class TemporalizeRequestPacket {
    private final BlockPos pos;

    public TemporalizeRequestPacket(BlockPos pos) {
        this.pos = pos;
    }

    public TemporalizeRequestPacket(FriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
    }

    public static void encode(TemporalizeRequestPacket pkt, FriendlyByteBuf buf) {
        buf.writeBlockPos(pkt.pos);
    }

    public static void handle(TemporalizeRequestPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null || !(player.level() instanceof ServerLevel level)) return;
            if (!(player.containerMenu instanceof TemporalForgeMenu menu) || !menu.stillValid(player)) return;
            var forge = menu.getBlockEntity();
            if (forge.getBlockPos().equals(pkt.pos) && forge.canStartTemporalize()) {
                forge.startTemporalize(level);
                PlayerActionAnimation.play(player, PlayerActionAnimation.Action.FORGE);
            }
        });
        ctx.setPacketHandled(true);
    }
}
