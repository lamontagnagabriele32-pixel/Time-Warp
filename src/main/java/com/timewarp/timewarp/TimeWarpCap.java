package com.timewarp.timewarp;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

public class TimeWarpCap implements INBTSerializable<CompoundTag> {

    public static final Capability<TimeWarpCap> CAP = CapabilityManager.get(new CapabilityToken<>() {});

    private static final int REWIND_TICKS = 200;           // 10 secondi di storia
    private static final long COOLDOWN_TICKS = 6000L;      // 5 minuti = 6000 tick
    private static final Map<UUID, ServerBossEvent> bossBars = new HashMap<>();

    private final Deque<PlayerState> history = new ArrayDeque<>();
    private long cooldownEnd = 0;

    private static class PlayerState {
        final Vec3 pos;
        final float health, saturation, expProgress;
        final int foodLevel, selectedSlot, expLevel;
        final ItemStack[] inventory;
        final BlockPos blockPos;
        final Direction facing;
        final ResourceLocation dimension;
        final String worldKey;

        PlayerState(ServerPlayer player) {
            this.pos = player.position();
            this.health = player.getHealth();
            this.foodLevel = player.getFoodData().getFoodLevel();
            this.saturation = player.getFoodData().getSaturationLevel();
            this.expProgress = player.experienceProgress;
            this.expLevel = player.experienceLevel;
            this.selectedSlot = player.getInventory().selected;
            this.blockPos = player.blockPosition();
            this.facing = player.getDirection();
            this.dimension = player.level().dimension().location();
            // Use level name + dimension type + dimension location as unique world identifier
            String levelName = player.getServer().getWorldData().getLevelName();
            ResourceLocation dimensionType = player.level().dimensionType().effectsLocation();
            this.worldKey = levelName + "_" + dimensionType + "_" + this.dimension;

            inventory = new ItemStack[41];
            for (int i = 0; i < 36; i++) inventory[i] = player.getInventory().items.get(i).copy();
            for (int i = 0; i < 4; i++) inventory[36 + i] = player.getInventory().armor.get(i).copy();
            inventory[40] = player.getOffhandItem().copy();
        }

        void restore(ServerPlayer player) {
            player.setPos(pos.x, pos.y, pos.z);
            player.setHealth(health);
            player.getFoodData().setFoodLevel(foodLevel);
            player.getFoodData().setSaturation(saturation);
            player.experienceLevel = expLevel;
            player.experienceProgress = expProgress;
            player.getInventory().selected = selectedSlot;

            for (int i = 0; i < 36; i++) player.getInventory().items.set(i, inventory[i].copy());
            for (int i = 0; i < 4; i++) player.getInventory().armor.set(i, inventory[36 + i].copy());
            player.getInventory().offhand.set(0, inventory[40].copy());

            player.containerMenu.broadcastChanges();
        }
    }

    // ================== EFFETTO AURA VIOLA ==================
    private void spawnAuraEffect(ServerPlayer player) {
        if (!hasFullSet(player) || cooldownEnd > player.level().getGameTime()) return;

        ServerLevel level = (ServerLevel) player.level();
        level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.4, 0.6, 0.4, 0.03);
        level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 8, 0.4, 0.8, 0.4, 0.1);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.2, player.getZ(), 2, 0.3, 0.5, 0.3, 0.01);
    }

    // ================== BOSS BAR ==================
    public void updateBossBar(ServerPlayer player) {
        UUID uuid = player.getUUID();
        long now = player.level().getGameTime();

        if (cooldownEnd <= now) {
            ServerBossEvent bar = bossBars.remove(uuid);
            if (bar != null) {
                bar.removePlayer(player);
                try { ((ServerPlayer) player).connection.send(ClientboundBossEventPacket.createRemovePacket(bar.getId())); } catch (Exception e) { }
            }
            return;
        }

        ServerBossEvent bossEvent = bossBars.computeIfAbsent(uuid, u -> {
            ServerBossEvent ev = new ServerBossEvent(
                Component.translatable("timewarp.bossbar.title"),
                BossEvent.BossBarColor.PURPLE,
                BossEvent.BossBarOverlay.PROGRESS
            );
            ev.setCreateWorldFog(false);
            return ev;
        });

        long remaining = cooldownEnd - now;
        float progress = Math.min(1.0f, (float) remaining / COOLDOWN_TICKS);
        long seconds = remaining / 20;
        long minutes = seconds / 60;
        seconds %= 60;

        bossEvent.setName(Component.translatable("timewarp.bossbar.cooldown", String.format("%d:%02d", minutes, seconds)));
        bossEvent.setProgress(progress);
        bossEvent.addPlayer(player);
        // Ensure the player receives the boss add packet on login (some clients miss the add during the join sequence)
        try {
            ((ServerPlayer) player).connection.send(ClientboundBossEventPacket.createAddPacket(bossEvent));
        } catch (Exception e) {
            TimeWarp.LOGGER.debug("TimeWarpCap.updateBossBar: failed to send boss add packet to {}: {}", player.getName().getString(), e.getMessage());
        }
        
        // Send update packet to ensure synchronization
        try {
            ((ServerPlayer) player).connection.send(ClientboundBossEventPacket.createUpdateProgressPacket(bossEvent));
            ((ServerPlayer) player).connection.send(ClientboundBossEventPacket.createUpdateNamePacket(bossEvent));
        } catch (Exception e) {
            TimeWarp.LOGGER.debug("TimeWarpCap.updateBossBar: failed to send boss update packet to {}: {}", player.getName().getString(), e.getMessage());
        }
    }

    public void clearBossBar(ServerPlayer player) {
        ServerBossEvent bar = bossBars.remove(player.getUUID());
        if (bar != null) {
            bar.removePlayer(player);
            try {
                ((ServerPlayer) player).connection.send(ClientboundBossEventPacket.createRemovePacket(bar.getId()));
            } catch (Exception e) { TimeWarp.LOGGER.debug("TimeWarpCap.clearBossBar: failed to send remove packet: {}", e.getMessage()); }
        }
    }

    // Visible/sound announcements for cooldown lifecycle
    private void announceCooldownStart(ServerPlayer player) {
        long now = player.level().getGameTime();
        long remaining = cooldownEnd - now;
        if (remaining <= 0) return;
        long seconds = remaining / 20;
        long minutes = seconds / 60;
        seconds %= 60;
        Component msg = Component.translatable("timewarp.message.cooldown_started", String.format("%d:%02d", minutes, seconds));
        // Chat + actionbar
        player.displayClientMessage(msg, false);
        player.displayClientMessage(msg, true);
        // Particles + sound for visibility
        if (player.level() instanceof ServerLevel lvl) {
            lvl.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.6, 0.6, 0.6, 0.02);
        }
        player.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 1.0f, 1.0f);
        TimeWarp.LOGGER.debug("TimeWarpCap.announceCooldownStart: notified {} (remainingTicks={})", player.getName().getString(), remaining);

        // Persist remaining cooldown immediately so it survives immediate logout/server stop
        try {
            CompoundTag ptag = player.getPersistentData();
            CompoundTag persisted = ptag.contains(Player.PERSISTED_NBT_TAG) ? ptag.getCompound(Player.PERSISTED_NBT_TAG) : new CompoundTag();
            persisted.putLong("TimeWarpCooldownRemaining", remaining);
            ptag.put(Player.PERSISTED_NBT_TAG, persisted);
            TimeWarp.LOGGER.debug("TimeWarpCap.announceCooldownStart: persisted remainingCooldownTicks={} for {}", remaining, player.getName().getString());
        } catch (Throwable t) {
            TimeWarp.LOGGER.debug("TimeWarpCap.announceCooldownStart: failed to persist remaining ticks: {}", t.toString());
        }

        // Also persist to world saved data so it survives server stop and other edge cases
        try {
            if (player.level() instanceof ServerLevel lvl) {
                TimeWarpSavedData sd = TimeWarpSavedData.get(lvl);
                sd.putCooldown(player.getUUID(), cooldownEnd);
                TimeWarp.LOGGER.debug("TimeWarpCap.announceCooldownStart: saved cooldownEnd={} to world data for {}", cooldownEnd, player.getName().getString());
            }
        } catch (Throwable t) {
            TimeWarp.LOGGER.debug("TimeWarpCap.announceCooldownStart: failed to save to world data: {}", t.toString());
        }
    }

    private void announceCooldownEnd(ServerPlayer player) {
        Component msg = Component.translatable("timewarp.message.cooldown_ended");
        // Send a clear system message plus actionbar so player notices
        try { player.sendSystemMessage(msg); } catch (Exception e) { /* ignore */ }
        player.displayClientMessage(msg, true);
        // Particles + sound for visibility
        if (player.level() instanceof ServerLevel lvl) {
            lvl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 60, 0.6, 1.0, 0.6, 0.05);
        }
        player.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.0f, 1.8f);
        TimeWarp.LOGGER.debug("TimeWarpCap.announceCooldownEnd: notified {}", player.getName().getString());
    }

    // ================== TICK ==================
    public void tick(ServerPlayer player) {
        long now = player.level().getGameTime();
        ResourceLocation currentDim = player.level().dimension().location();
        // Calculate current world key the same way as in PlayerState
        String levelName = player.getServer().getWorldData().getLevelName();
        ResourceLocation dimensionType = player.level().dimensionType().effectsLocation();
        String currentWorldKey = levelName + "_" + dimensionType + "_" + currentDim;

        if (player.tickCount % 20 == 0) updateBossBar(player);
        // Spawn aura less frequently to reduce load and only when ready
        if (player.tickCount % 40 == 0 && cooldownEnd == 0) spawnAuraEffect(player);

        if (cooldownEnd > 0 && now >= cooldownEnd) {
            cooldownEnd = 0;
            // Announce cooldown end with visible feedback
            announceCooldownEnd(player);
            // Remove from world-saved data
            try {
                if (player.level() instanceof ServerLevel lvl) {
                    TimeWarpSavedData sd = TimeWarpSavedData.get(lvl);
                    sd.removeCooldown(player.getUUID());
                    TimeWarp.LOGGER.debug("TimeWarpCap: removed saved cooldown for {}", player.getName().getString());
                }
            } catch (Throwable t) {
                TimeWarp.LOGGER.debug("TimeWarpCap: failed to remove saved cooldown: {}", t.toString());
            }
            clearBossBar(player);
        }

        if (!hasFullSet(player) || cooldownEnd > 0) return;

        // Clear history if player changed dimension OR world and immediately save current state
        if (!history.isEmpty()) {
            ResourceLocation lastDim = history.peekLast().dimension;
            String lastWorldKey = history.peekLast().worldKey;
            if (!lastDim.equals(currentDim) || !lastWorldKey.equals(currentWorldKey)) {
                history.clear();
                TimeWarp.LOGGER.info("TimeWarpCap.tick: cleared history for {} due to dimension/world change from {}/{} to {}/{}", player.getName().getString(), lastDim, lastWorldKey, currentDim, currentWorldKey);
                // Immediately save current state as the first sample in the new dimension/world
                history.addLast(new PlayerState(player));
                TimeWarp.LOGGER.info("TimeWarpCap.tick: saved initial sample for {} in new dimension/world {}/{}", player.getName().getString(), currentDim, currentWorldKey);
                return;
            }
        }

        history.addLast(new PlayerState(player));
        if (history.size() > REWIND_TICKS + 20) history.removeFirst();
        
        // Debug logging
        if (player.tickCount % 100 == 0) {
            TimeWarp.LOGGER.debug("TimeWarpCap.tick: player {} in dimension {}/world {}, history size: {}", player.getName().getString(), currentDim, currentWorldKey, history.size());
        }
    }

    public boolean tryRewind(ServerPlayer player) {
        if (cooldownEnd > player.level().getGameTime() || history.isEmpty()) return false;

        ResourceLocation currentDim = player.level().dimension().location();
        // Calculate current world key the same way as in PlayerState
        String levelName = player.getServer().getWorldData().getLevelName();
        ResourceLocation dimensionType = player.level().dimensionType().effectsLocation();
        String currentWorldKey = levelName + "_" + dimensionType + "_" + currentDim;
        
        // Filter history to only include states from current dimension AND world
        Deque<PlayerState> filteredHist = new ArrayDeque<>();
        for (PlayerState state : history) {
            if (state.dimension.equals(currentDim) && state.worldKey.equals(currentWorldKey)) {
                filteredHist.addLast(state);
            }
        }
        
        if (filteredHist.isEmpty()) {
            TimeWarp.LOGGER.debug("TimeWarpCap.tryRewind: no history states for current dimension {}/world {} for player {}", currentDim, currentWorldKey, player.getName().getString());
            return false;
        }

        PlayerState state = filteredHist.getLast();
        state.restore(player);

        ((ServerLevel) player.level()).sendParticles(ParticleTypes.REVERSE_PORTAL,
                player.getX(), player.getY() + 1, player.getZ(), 120, 0.6, 1.0, 0.6, 0.2);

        player.playNotifySound(SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.2f, 0.8f);

        cooldownEnd = player.level().getGameTime() + COOLDOWN_TICKS;
        updateBossBar(player);
        history.clear();

        // Announce cooldown start visibly and audibly
        announceCooldownStart(player);

        player.displayClientMessage(Component.translatable("timewarp.message.rewind"), true);
        return true;
    }

    // ================== CONTROLLO SET CON ENCHANTMENT – SICURO E FUNZIONANTE ==================
    public boolean hasFullSet(Player player) {
        return com.timewarp.timewarp.enchantment.TimeWarpEnchantment.getEnchantmentLevel(player.getItemBySlot(EquipmentSlot.HEAD), player.level()) > 0 &&
               com.timewarp.timewarp.enchantment.TimeWarpEnchantment.getEnchantmentLevel(player.getItemBySlot(EquipmentSlot.CHEST), player.level()) > 0 &&
               com.timewarp.timewarp.enchantment.TimeWarpEnchantment.getEnchantmentLevel(player.getItemBySlot(EquipmentSlot.LEGS), player.level()) > 0 &&
               com.timewarp.timewarp.enchantment.TimeWarpEnchantment.getEnchantmentLevel(player.getItemBySlot(EquipmentSlot.FEET), player.level()) > 0;
    }

    public long getCooldownEnd() { return cooldownEnd; }
    public void setCooldownEnd(long time) { this.cooldownEnd = time; }

    // Helper to set remaining ticks directly
    public void setRemainingTicks(long ticks, ServerPlayer player) {
        if (ticks <= 0) {
            this.cooldownEnd = 0; return;
        }
        long now = player.level().getGameTime();
        this.cooldownEnd = now + ticks;
    }

    // ================== NBT ==================
    @Override
    public CompoundTag serializeNBT() {
        CompoundTag nbt = new CompoundTag();
        nbt.putLong("CooldownEnd", cooldownEnd);
        return nbt;
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        this.cooldownEnd = nbt.getLong("CooldownEnd");
    }
}
