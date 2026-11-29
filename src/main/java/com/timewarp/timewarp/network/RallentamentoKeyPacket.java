package com.timewarp.timewarp.network;

import com.timewarp.timewarp.CooldownManager;
import com.timewarp.timewarp.enchantment.SpaceEnchantmentEvents;
import com.timewarp.timewarp.init.TimeWarpItems;
import com.timewarp.timewarp.init.TimeWarpParticles;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

/** Requests recall. Timing, destination and vital state are determined on the server. */
public record RallentamentoKeyPacket(boolean animated) {
    private static final int COOLDOWN_MS = 30_000;
    private static final Map<ServerPlayer, Pending> PENDING = new HashMap<>();

    private record Pending(ServerLevel level, Vec3 position, float yaw, float pitch, float health,
                           int food, long finishAt) {}

    public RallentamentoKeyPacket(FriendlyByteBuf buffer) {
        this(buffer.readBoolean());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(animated);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() != null) request(context.getSender());
        });
        context.setPacketHandled(true);
    }

    private void request(ServerPlayer player) {
        if (PENDING.containsKey(player) || !player.isAlive() || player.isSpectator() || player.isPassenger()) return;
        if (!SpaceEnchantmentEvents.hasAnyRecallEnchantment(player)) {
            player.displayClientMessage(Component.translatable("timewarp.message.require_enchanted_armor"), true);
            return;
        }
        if (CooldownManager.isOnCooldown(player.getUUID(), CooldownManager.RECALL)) {
            long seconds = CooldownManager.getRemainingCooldown(player.getUUID(), CooldownManager.RECALL) / 1000;
            player.displayClientMessage(Component.translatable("timewarp.message.recall_cooldown", seconds + "s"), true);
            return;
        }
        var level = player.serverLevel();
        var snapshot = new Pending(level, player.position(), player.getYRot(), player.getXRot(), player.getHealth(),
                player.getFoodData().getFoodLevel(), level.getGameTime() + PlayerActionAnimation.Action.RECALL.ticks);
        if (animated) {
            PENDING.put(player, snapshot);
            PlayerActionAnimation.play(player, PlayerActionAnimation.Action.RECALL);
        } else {
            complete(player, snapshot);
        }
    }

    public static void tick(ServerPlayer player) {
        var snapshot = PENDING.get(player);
        if (snapshot == null) return;
        if (player.level() != snapshot.level() || !player.isAlive() || player.isPassenger()
                || player.position().distanceToSqr(snapshot.position()) > 0.04
                || !SpaceEnchantmentEvents.hasAnyRecallEnchantment(player)) {
            cancel(player);
        } else if (snapshot.level().getGameTime() >= snapshot.finishAt()) {
            cancel(player);
            complete(player, snapshot);
        }
    }

    public static void cancel(ServerPlayer player) {
        if (PENDING.remove(player) != null) PlayerActionAnimation.stop(player, PlayerActionAnimation.Action.RECALL);
    }

    private static void complete(ServerPlayer player, Pending snapshot) {
        var space = SpaceEnchantmentEvents.getSpaceEnchantment();
        if (space != null && EnchantmentHelper.getEnchantmentLevel(space, player) > 0) {
            recallToSpawn(player, snapshot.level());
        } else {
            var position = snapshot.position();
            player.teleportTo(snapshot.level(), position.x, position.y, position.z, snapshot.yaw(), snapshot.pitch());
            player.setHealth(snapshot.health());
            player.getFoodData().setFoodLevel(snapshot.food());
        }
        var level = player.serverLevel();
        level.sendParticles(TimeWarpParticles.TEMPORAL_PARTICLE.get(), player.getX(), player.getY() + 0.9,
                player.getZ(), 28, 0.45, 0.45, 0.45, 0.045);
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.2f);
        CooldownManager.startCooldown(player.getUUID(), CooldownManager.RECALL, COOLDOWN_MS);
        player.getCooldowns().addCooldown(TimeWarpItems.RECALL_CORE.get(), COOLDOWN_MS / 50);
    }

    private static void recallToSpawn(ServerPlayer player, ServerLevel current) {
        var target = current.getServer().getLevel(player.getRespawnDimension());
        var respawn = player.getRespawnPosition();
        if (target != null && respawn != null) {
            var position = net.minecraft.world.entity.player.Player.findRespawnPositionAndUseSpawnBlock(
                    target, respawn, player.getRespawnAngle(), player.isRespawnForced(), true);
            if (position.isPresent()) {
                var at = position.orElseThrow();
                player.teleportTo(target, at.x, at.y, at.z, player.getRespawnAngle(), 0f);
                return;
            }
        }
        var overworld = current.getServer().getLevel(Level.OVERWORLD);
        var destination = overworld == null ? current : overworld;
        BlockPos spawn = destination.getSharedSpawnPos();
        int y = destination.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ());
        player.teleportTo(destination, spawn.getX() + 0.5, y, spawn.getZ() + 0.5, player.getYRot(), player.getXRot());
    }
}
