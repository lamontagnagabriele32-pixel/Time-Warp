package com.timewarp.timewarp.network;

import com.timewarp.timewarp.CooldownManager;
import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.enchantment.TimeWarpEnchantment;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class AreaAbilityPacket {

    private static final int COOLDOWN_SECONDS = 30;
    private static final int COOLDOWN_MS = COOLDOWN_SECONDS * 1000;
    private static final int AOE_RADIUS = 5;
    private static final int SLOWNESS_DURATION = 5 * 20; // 5 seconds in ticks
    private static final int SLOWNESS_AMPLIFIER = 2; // Slowness III

    public AreaAbilityPacket() {
    }

    public AreaAbilityPacket(FriendlyByteBuf buf) {
    }

    public static void encode(AreaAbilityPacket pkt, FriendlyByteBuf buf) {
    }

    public static void handle(AreaAbilityPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;

            // Check if player has TimeWarp enchantment
            if (!TimeWarpEnchantment.hasFullArmorSet(player) || !TimeWarpEnchantment.hasAnyEnchant(player)) {
                player.displayClientMessage(Component.translatable("timewarp.message.require_enchanted_armor"), true);
                return;
            }

            UUID id = player.getUUID();

            // Check cooldown using unified CooldownManager
            if (CooldownManager.isOnCooldown(id, CooldownManager.AREA_ABILITY)) {
                long remaining = CooldownManager.getRemainingCooldown(id, CooldownManager.AREA_ABILITY);
                long seconds = remaining / 1000;
                player.displayClientMessage(Component.translatable("timewarp.message.area_ability_cooldown", seconds + "s"), true);
                return;
            }

            ServerLevel level = (ServerLevel) player.level();
            PlayerActionAnimation.play(player, PlayerActionAnimation.Action.ABILITY);

            // Apply AoE Slowness to nearby mobs
            int affectedMobs = 0;
            for (Entity entity : level.getEntities(player, player.getBoundingBox().inflate(AOE_RADIUS))) {
                if (entity instanceof LivingEntity livingEntity && entity != player) {
                    // Apply Slowness effect
                    livingEntity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOWNESS_DURATION, SLOWNESS_AMPLIFIER, false, false));
                    affectedMobs++;
                }
            }

            // Sparse markers trace the actual radius on the ground.
            double playerX = player.getX();
            double playerY = player.getY();
            double playerZ = player.getZ();
            
            // Create horizontal ring of particles with fewer particles but more spread
            for (int i = 0; i < 16; i++) {
                double angle = i * Math.PI / 8;
                double offsetX = Math.cos(angle) * AOE_RADIUS;
                double offsetZ = Math.sin(angle) * AOE_RADIUS;
                level.sendParticles(com.timewarp.timewarp.init.TimeWarpParticles.TEMPORAL_PARTICLE.get(),
                        playerX + offsetX, playerY + 0.5, playerZ + offsetZ, 1, 0, 0.1, 0, 0.015);
            }

            // Single burst at center for visual emphasis
            level.sendParticles(ParticleTypes.PORTAL, playerX, playerY + 1.0, playerZ, 8, 0.8, 0.8, 0.8, 0.15);

            // Sound feedback
            level.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 1.2F);

            // Feedback message
            if (affectedMobs > 0) {
                player.displayClientMessage(Component.translatable("timewarp.message.area_ability_success", affectedMobs), true);
            } else {
                player.displayClientMessage(Component.translatable("timewarp.message.area_ability_no_targets"), true);
            }

            TimeWarp.LOGGER.info("AreaAbility: {} used area ability, affected {} mobs", player.getName().getString(), affectedMobs);

            // Start cooldown using unified CooldownManager
            CooldownManager.startCooldown(id, CooldownManager.AREA_ABILITY, COOLDOWN_MS);
        });
        ctx.setPacketHandled(true);
    }
}
