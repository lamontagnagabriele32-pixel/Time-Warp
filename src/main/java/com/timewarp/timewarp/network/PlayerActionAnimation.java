package com.timewarp.timewarp.network;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.client.PlayerAnimationSetup;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/** Server-confirmed one-shot gestures, sent to the actor and their observers. */
public record PlayerActionAnimation(int actor, UUID player, Action action, int elapsed, boolean stop) {
    public enum Action {
        RECALL("recall", 60), MACHINE("machine", 16), FORGE("forge", 26), RUNE("rune", 22),
        PROJECTOR("projector", 24), INSPECT("inspect", 16), ABILITY("ability", 24);

        public final ResourceLocation clip;
        public final int ticks;

        Action(String clip, int ticks) {
            this.clip = ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, clip);
            this.ticks = ticks;
        }
    }

    private record Playing(Action action, Level level, long startedAt) {}
    private static final Map<ServerPlayer, Playing> ACTIVE = new HashMap<>();

    public PlayerActionAnimation(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readUUID(), buffer.readEnum(Action.class), buffer.readVarInt(), buffer.readBoolean());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(actor).writeUUID(player).writeEnum(action).writeVarInt(elapsed).writeBoolean(stop);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> PlayerAnimationSetup.receive(this)));
        context.setPacketHandled(true);
    }

    public static void play(Player player, Action action) {
        if (!(player instanceof ServerPlayer actor) || actor.connection == null || !actor.isAlive()) return;
        var previous = ACTIVE.get(actor);
        if (previous != null && previous.level() == actor.level()) {
            long elapsed = actor.level().getGameTime() - previous.startedAt();
            if (elapsed < previous.action().ticks && previous.action() == Action.RECALL) return;
            if (previous.action() == action && elapsed < 4) return;
        }
        ACTIVE.put(actor, new Playing(action, actor.level(), actor.level().getGameTime()));
        broadcast(actor, action, false);
    }

    public static void stop(ServerPlayer actor, Action action) {
        var previous = ACTIVE.get(actor);
        if (previous != null && previous.action() == action) clear(actor);
    }

    public static void clear(ServerPlayer actor) {
        var previous = ACTIVE.remove(actor);
        if (previous != null && actor.connection != null) broadcast(actor, previous.action(), true);
    }

    public static void tick(ServerPlayer actor) {
        var current = ACTIVE.get(actor);
        if (current == null) return;
        if (actor.level() != current.level() || !actor.isAlive() || (actor.isPassenger() && current.action() == Action.RECALL)) {
            clear(actor);
        } else if (actor.level().getGameTime() - current.startedAt() >= current.action().ticks) {
            ACTIVE.remove(actor);
        }
    }

    public static void sendCurrent(ServerPlayer actor, ServerPlayer observer) {
        var current = ACTIVE.get(actor);
        if (current == null || current.level() != observer.level()) return;
        long elapsed = actor.level().getGameTime() - current.startedAt();
        if (elapsed < current.action().ticks) {
            TimeWarp.NETWORK.send(PacketDistributor.PLAYER.with(() -> observer),
                    new PlayerActionAnimation(actor.getId(), actor.getUUID(), current.action(), (int) elapsed, false));
        }
    }

    private static void broadcast(ServerPlayer actor, Action action, boolean stop) {
        TimeWarp.NETWORK.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> actor),
                new PlayerActionAnimation(actor.getId(), actor.getUUID(), action, 0, stop));
    }
}
