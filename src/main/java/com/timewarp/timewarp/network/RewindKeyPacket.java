package com.timewarp.timewarp.network;

/**
 * Deprecated stub replaced by automatic rewind logic.
 * The packet used to be sent by the client when pressing the REWIND key.
 * Rewind is now performed automatically on fatal hits; this class remains
 * as a harmless stub for compatibility and will be removed in a future update.
 */
@Deprecated
public final class RewindKeyPacket {
    private RewindKeyPacket() {}
    public static void encode(RewindKeyPacket pkt, net.minecraft.network.FriendlyByteBuf buf) {}
    public RewindKeyPacket(net.minecraft.network.FriendlyByteBuf buf) {}
    public static void handle(RewindKeyPacket pkt, java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctxSupplier) {
        // no-op: manual rewind removed
        ctxSupplier.get().setPacketHandled(true);
    }
}
