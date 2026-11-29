package com.timewarp.timewarp.enchantment;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.init.TimeWarpEnchantments;
import com.timewarp.timewarp.TimeWarpConfig;
import com.timewarp.timewarp.SnapshotStorage;
import com.timewarp.timewarp.CooldownStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import com.timewarp.timewarp.init.TimeWarpItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import com.timewarp.timewarp.TimeWarpSavedData;
import com.timewarp.timewarp.TimeWarpProvider;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.Level;
import net.minecraft.core.Holder;
import java.util.Optional;
import java.util.Collections;

public class TimeWarpEnchantment {

    private static final ResourceLocation TIME_WARP_ID = ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "time_warp");

    public static Optional<Enchantment> getTimeWarpEnchantment(Level level) {
        // Use the registry access from the level (works on both client and server).
        return Optional.ofNullable(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).get(TIME_WARP_ID));
    }

    public static int getEnchantmentLevel(ItemStack stack, Level level) {
        return getTimeWarpEnchantment(level).map(enchantment -> EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack)).orElse(0);
    }

    public static Iterable<ItemStack> getArmorSlots(Player player) {
        return player.getInventory().armor;
    }

    private static final Map<UUID, ServerBossEvent> BOSSBARS = new HashMap<>();
    private static final Map<UUID, Deque<SavedState>> HISTORY = new HashMap<>();
    private record TimelineSelection(ResourceLocation dimension, Set<Long> allowedTimes, long expiresAt) {}
    private static final Map<UUID, TimelineSelection> TIMELINE_SELECTIONS = new HashMap<>();
    private static final Set<UUID> REWIND_IN_PROGRESS = ConcurrentHashMap.newKeySet();

    // Interval in seconds between saved snapshots. Set to 10s as requested.
    public static final int SAMPLE_INTERVAL_SECONDS = 10;

    // Helper method to get cooldown key (UUID + world key)
    private static String getCooldownKey(Player player) {
        UUID id = player.getUUID();
        String levelName = ((ServerLevel) player.level()).getServer().getWorldData().getLevelName();
        ResourceLocation dimensionType = player.level().dimensionType().effectsLocation();
        ResourceLocation dimension = player.level().dimension().location();
        String worldKey = levelName + "_" + dimensionType + "_" + dimension;
        return "timewarp_cooldown_" + id + "_" + worldKey;
    }

    // Helper method to get cooldown length key
    private static String getCooldownLengthKey(Player player) {
        UUID id = player.getUUID();
        String levelName = ((ServerLevel) player.level()).getServer().getWorldData().getLevelName();
        ResourceLocation dimensionType = player.level().dimensionType().effectsLocation();
        ResourceLocation dimension = player.level().dimension().location();
        String worldKey = levelName + "_" + dimensionType + "_" + dimension;
        return "timewarp_cooldown_length_" + id + "_" + worldKey;
    }

    /**
     * Whether the player currently has an active TimeWarp cooldown. Used to gate every rewind
     * path (levels I-IV already checked this inline; level V - the Timeline GUI - previously did
     * not check it at all, letting a player bypass the cooldown entirely).
     */
    private static boolean isOnCooldown(Player player) {
        if (!(player instanceof ServerPlayer sp)) {
            return false;
        }
        String cooldownKey = getCooldownKey(player);
        long now = player.level().getGameTime();
        long cd = 0L;
        try {
            CompoundTag ptag = sp.getPersistentData();
            cd = ptag.getLong(cooldownKey);
        } catch (Throwable t) {
            TimeWarp.LOGGER.debug("TimeWarp.isOnCooldown: failed to read cooldown from player data: {}", t.toString());
        }
        return cd > now;
    }

    private static class SavedState {
        final Vec3 pos;
        final float health;
        final int foodLevel;
        final float saturation;
        final int expLevel;
        final float expProgress;
        final int selectedSlot;
        final ItemStack[] inventory;
        final BlockPos blockPos;
        final long savedTime;
        final long realTimeMillis;
        final float yaw, pitch;
        final ResourceLocation dimension;
        final String worldKey;

        SavedState(Player p) {
            this.pos = p.position();
            this.health = p.getHealth();
            this.foodLevel = p.getFoodData().getFoodLevel();
            this.saturation = p.getFoodData().getSaturationLevel();
            this.expProgress = p.experienceProgress;
            this.expLevel = p.experienceLevel;
            this.selectedSlot = p.getInventory().selected;
            this.yaw = p.getYRot();
            this.pitch = p.getXRot();
            this.blockPos = p.blockPosition();
            this.savedTime = p.level().getGameTime();
            this.realTimeMillis = System.currentTimeMillis();
            this.dimension = p.level().dimension().location();
            // Use level name + level hash as unique world identifier
            String levelName = ((ServerLevel) p.level()).getServer().getWorldData().getLevelName();
            // Use the level's dimension type registry key as part of the identifier
            ResourceLocation dimensionType = p.level().dimensionType().effectsLocation();
            this.worldKey = levelName + "_" + dimensionType + "_" + p.level().dimension().location();

            inventory = new ItemStack[41];
            for (int i = 0; i < 36; i++) inventory[i] = p.getInventory().getItem(i).copy();
            // Save armor in correct slot order: HEAD, CHEST, LEGS, FEET
            inventory[36] = p.getItemBySlot(EquipmentSlot.HEAD).copy();
            inventory[37] = p.getItemBySlot(EquipmentSlot.CHEST).copy();
            inventory[38] = p.getItemBySlot(EquipmentSlot.LEGS).copy();
            inventory[39] = p.getItemBySlot(EquipmentSlot.FEET).copy();
            inventory[40] = p.getOffhandItem().copy();
        }

        // Constructor for loading from NBT
        SavedState(CompoundTag tag) {
            this.pos = new Vec3(tag.getDouble("PosX"), tag.getDouble("PosY"), tag.getDouble("PosZ"));
            this.health = tag.getFloat("Health");
            this.foodLevel = tag.getInt("FoodLevel");
            this.saturation = tag.getFloat("Saturation");
            this.expProgress = tag.getFloat("ExpProgress");
            this.expLevel = tag.getInt("ExpLevel");
            this.selectedSlot = tag.getInt("SelectedSlot");
            this.yaw = tag.getFloat("Yaw");
            this.pitch = tag.getFloat("Pitch");
            this.blockPos = new BlockPos(tag.getInt("BlockPosX"), tag.getInt("BlockPosY"), tag.getInt("BlockPosZ"));
            this.savedTime = tag.getLong("SavedTime");
            // Snapshots saved before this field existed simply won't have a real-world timestamp;
            // the client falls back to showing the in-game day/time for those.
            this.realTimeMillis = tag.contains("RealTimeMillis") ? tag.getLong("RealTimeMillis") : 0L;
            this.dimension = ResourceLocation.parse(tag.getString("Dimension"));
            this.worldKey = tag.getString("WorldKey");

            inventory = new ItemStack[41];
            for (int i = 0; i < 41; i++) {
                if (tag.contains("Inventory" + i)) {
                    inventory[i] = ItemStack.of(tag.getCompound("Inventory" + i));
                } else {
                    inventory[i] = ItemStack.EMPTY;
                }
            }
        }

        CompoundTag toNBT() {
            CompoundTag tag = new CompoundTag();
            tag.putDouble("PosX", pos.x);
            tag.putDouble("PosY", pos.y);
            tag.putDouble("PosZ", pos.z);
            tag.putFloat("Health", health);
            tag.putInt("FoodLevel", foodLevel);
            tag.putFloat("Saturation", saturation);
            tag.putFloat("ExpProgress", expProgress);
            tag.putInt("ExpLevel", expLevel);
            tag.putInt("SelectedSlot", selectedSlot);
            tag.putFloat("Yaw", yaw);
            tag.putFloat("Pitch", pitch);
            tag.putInt("BlockPosX", blockPos.getX());
            tag.putInt("BlockPosY", blockPos.getY());
            tag.putInt("BlockPosZ", blockPos.getZ());
            tag.putLong("SavedTime", savedTime);
            tag.putLong("RealTimeMillis", realTimeMillis);
            tag.putString("Dimension", dimension.toString());
            tag.putString("WorldKey", worldKey);

            for (int i = 0; i < 41; i++) {
                if (!inventory[i].isEmpty()) {
                    tag.put("Inventory" + i, inventory[i].save(new CompoundTag()));
                }
            }
            return tag;
        }

        void restore(ServerPlayer player) {
            player.teleportTo(pos.x, pos.y, pos.z);
            player.setYRot(yaw);
            player.setXRot(pitch);
            player.setHealth(health);
            player.getFoodData().setFoodLevel(foodLevel);
            player.getFoodData().setSaturation(saturation);
            player.experienceLevel = expLevel;
            player.experienceProgress = expProgress;
            player.getInventory().selected = selectedSlot;

            for (int i = 0; i < 36; i++) player.getInventory().setItem(i, inventory[i].copy());
            player.setItemSlot(EquipmentSlot.HEAD, inventory[36].copy());
            player.setItemSlot(EquipmentSlot.CHEST, inventory[37].copy());
            player.setItemSlot(EquipmentSlot.LEGS, inventory[38].copy());
            player.setItemSlot(EquipmentSlot.FEET, inventory[39].copy());
            player.setItemSlot(EquipmentSlot.OFFHAND, inventory[40].copy());

            player.containerMenu.broadcastChanges();
        }
    }

    public static int getMaxTimeWarpLevel(Player player) {
        int maxLevel = 0;
        for (ItemStack armor : player.getInventory().armor) {
            int level = getEnchantmentLevel(armor, player.level());
            if (level > maxLevel) {
                maxLevel = level;
            }
        }
        // The enchantment is no longer armor-exclusive (see time_warp.json) — a sword or
        // tool in either hand carrying it must count too, not just worn armor pieces.
        ItemStack mainHand = player.getMainHandItem();
        int mainHandLevel = getEnchantmentLevel(mainHand, player.level());
        if (mainHandLevel > maxLevel) {
            maxLevel = mainHandLevel;
        }
        ItemStack offHand = player.getOffhandItem();
        int offHandLevel = getEnchantmentLevel(offHand, player.level());
        if (offHandLevel > maxLevel) {
            maxLevel = offHandLevel;
        }
        return maxLevel;
    }

    public static int getRewindSecondsForLevel(int level) {
        return switch (level) {
            case 1 -> TimeWarpConfig.REWIND_SECONDS.get(); // Standard
            case 2 -> 15; // 15 seconds
            case 3 -> 20; // 20 seconds
            case 4 -> 25; // 25 seconds
            case 5 -> Integer.MAX_VALUE; // Unlimited (handled by GUI)
            default -> TimeWarpConfig.REWIND_SECONDS.get();
        };
    }

    public static boolean tryRewind(Player player, DamageSource source) {
        int enchantLevel = getMaxTimeWarpLevel(player);
        int baseSeconds = getRewindSecondsForLevel(enchantLevel);
        
        // Scarlet set bonus: minimum 20 seconds for levels I-IV
        boolean fullScarletSet = isFullScarletSet(player);
        if (fullScarletSet && enchantLevel < 5) {
            baseSeconds = Math.max(baseSeconds, 20);
        }
        
        return tryRewind(player, source, baseSeconds, enchantLevel);
    }

    public static boolean tryRewind(Player player, DamageSource source, int desiredSeconds) {
        int enchantLevel = getMaxTimeWarpLevel(player);
        return tryRewind(player, source, desiredSeconds, enchantLevel);
    }

    public static boolean tryRewind(Player player, DamageSource source, int desiredSeconds, int enchantLevel) {
        if (player.level().isClientSide()) return false;

        UUID id = player.getUUID();

        // Level V opens GUI instead of automatic rewind
        if (enchantLevel >= 5) {
            if (isOnCooldown(player)) {
                return false;
            }
            if (REWIND_IN_PROGRESS.contains(id)) {
                return false;
            }
            if (player instanceof ServerPlayer sp) {
                if (TIMELINE_SELECTIONS.containsKey(id)) return true;
                // Collect all available snapshots from memory and disk
                Deque<SavedState> hist = HISTORY.getOrDefault(id, new ArrayDeque<>());
                ResourceLocation currentDim = player.level().dimension().location();
                String levelName = ((ServerLevel) player.level()).getServer().getWorldData().getLevelName();
                ResourceLocation dimensionType = player.level().dimensionType().effectsLocation();
                String currentWorldKey = levelName + "_" + dimensionType + "_" + currentDim;
                
                List<com.timewarp.timewarp.network.TimelineDataPacket.SnapshotEntry> entries = new ArrayList<>();
                
                // Add in-memory snapshots
                for (SavedState state : hist) {
                    if (state.dimension.equals(currentDim) && state.worldKey.equals(currentWorldKey)) {
                        entries.add(new com.timewarp.timewarp.network.TimelineDataPacket.SnapshotEntry(
                            state.savedTime, state.pos.x, state.pos.y, state.pos.z,
                            state.yaw, state.pitch, state.health, state.foodLevel,
                            state.saturation, state.expLevel, state.expProgress,
                            state.selectedSlot, state.dimension, state.worldKey,
                            state.savedTime, state.realTimeMillis, state.inventory
                        ));
                    }
                }
                
                // Add disk snapshots
                SnapshotStorage storage = TimeWarp.getSnapshotStorage();
                if (storage != null) {
                    List<Long> snapshotIds = storage.listSnapshots(currentWorldKey, id);
                    for (Long snapshotId : snapshotIds) {
                        CompoundTag nbt = storage.loadSnapshot(currentWorldKey, id, snapshotId);
                        if (nbt != null) {
                            SavedState state = new SavedState(nbt);
                            if (state.dimension.equals(currentDim) && state.worldKey.equals(currentWorldKey)) {
                                entries.add(new com.timewarp.timewarp.network.TimelineDataPacket.SnapshotEntry(
                                    state.savedTime, state.pos.x, state.pos.y, state.pos.z,
                                    state.yaw, state.pitch, state.health, state.foodLevel,
                                    state.saturation, state.expLevel, state.expProgress,
                                    state.selectedSlot, state.dimension, state.worldKey,
                                    state.savedTime, state.realTimeMillis, state.inventory
                                ));
                            }
                        }
                    }
                }
                
                // Sort by timestamp (oldest first)
                entries.sort(Comparator.comparingLong(e -> e.timestamp));

                if (entries.isEmpty()) {
                    // No history at all: Level V offers no protection here, let the fatal hit proceed normally.
                    return false;
                }

                // Keep exactly the last recorded snapshot of each day - this is also the only
                // snapshot that's ever actually selectable in the GUI (day-granularity selection),
                // so this is both a precise (not approximate) and a very compact representation:
                // even a day-100 world sends at most ~100 entries instead of tens of thousands of
                // raw 10-second samples, and every single day - including the current one, the one
                // the player just died on - is guaranteed to keep its own exact last save.
                entries = collapseToLastPerDay(entries);
                if (entries.size() > MAX_TIMELINE_ENTRIES) {
                    entries = capTimelineEntries(entries, MAX_TIMELINE_ENTRIES);
                }

                Set<Long> allowedTimes = new HashSet<>();
                for (var entry : entries) allowedTimes.add(entry.timestamp);
                TIMELINE_SELECTIONS.put(id, new TimelineSelection(currentDim, allowedTimes, player.level().getGameTime() + 1200));
                // Hold the lethal hit while the player selects an authorized snapshot.
                com.timewarp.timewarp.network.TimelineDataPacket packet =
                    new com.timewarp.timewarp.network.TimelineDataPacket(id, entries);
                com.timewarp.timewarp.TimeWarp.NETWORK.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> sp), packet);
                return true;
            }
            return false;
        }
        
        // Prevent multiple simultaneous rewinds
        if (REWIND_IN_PROGRESS.contains(id)) {
            return false;
        }

        if (!hasFullArmorSet(player)) {
            return false;
        }

        boolean hasEnchant = hasAnyEnchant(player);
        if (!hasEnchant) {
            return false;
        }

        // Edge case: Check if player is in void or lava - prevent rewind if too deep
        if (player.getY() < -64) {
            return false;
        }

        // Edge case: Check if player is in lava without fire protection
        if (player.isOnFire() && !player.hasEffect(MobEffects.FIRE_RESISTANCE)) {
            return false;
        }

        boolean fullScarletSet = isFullScarletSet(player);
        if (fullScarletSet) {
            desiredSeconds = Math.max(desiredSeconds, 20);
        }

        String cooldownKey = getCooldownKey(player);
        long now = player.level().getGameTime();
        // Read cooldown from player persistent data
        long cd = 0L;
        if (player instanceof ServerPlayer sp) {
            try {
                CompoundTag ptag = sp.getPersistentData();
                cd = ptag.getLong(cooldownKey);
            } catch (Throwable t) {
                TimeWarp.LOGGER.debug("TimeWarp.tryRewind: failed to read cooldown from player data: {}", t.toString());
            }
        }
        if (cd > now) {
            return false;
        }

        Deque<SavedState> hist = HISTORY.getOrDefault(id, new ArrayDeque<>());
        ResourceLocation currentDim = player.level().dimension().location();
        // Calculate current world key the same way as in SavedState
        String levelName = ((ServerLevel) player.level()).getServer().getWorldData().getLevelName();
        ResourceLocation dimensionType = player.level().dimensionType().effectsLocation();
        String currentWorldKey = levelName + "_" + dimensionType + "_" + currentDim;
        
        // Filter history to only include states from current dimension AND world
        Deque<SavedState> filteredHist = new ArrayDeque<>();
        for (SavedState state : hist) {
            if (state.dimension.equals(currentDim) && state.worldKey.equals(currentWorldKey)) {
                filteredHist.addLast(state);
            }
        }
        
        // If we have filtered states, use them; otherwise use original (for backwards compatibility)
        Deque<SavedState> effectiveHist = filteredHist.isEmpty() ? hist : filteredHist;
        
        int desiredSamples = 1 + ((desiredSeconds + SAMPLE_INTERVAL_SECONDS - 1) / SAMPLE_INTERVAL_SECONDS); // include current sample plus older samples
        int histSamples = effectiveHist.size();
        if (histSamples < desiredSamples) {
            // Try to load from encrypted disk storage as fallback
            SnapshotStorage storage = TimeWarp.getSnapshotStorage();
            if (storage != null) {
                List<Long> snapshotIds = storage.listSnapshots(currentWorldKey, id);
                // Sort by tick time (descending - newest first)
                snapshotIds.sort(Collections.reverseOrder());
                
                Deque<SavedState> diskLoadedHist = new ArrayDeque<>();
                for (Long snapshotId : snapshotIds) {
                    CompoundTag nbt = storage.loadSnapshot(currentWorldKey, id, snapshotId);
                    if (nbt != null) {
                        SavedState state = new SavedState(nbt);
                        // Only add if it matches current dimension and world
                        if (state.dimension.equals(currentDim) && state.worldKey.equals(currentWorldKey)) {
                            diskLoadedHist.addLast(state);
                        }
                    }
                    if (diskLoadedHist.size() >= desiredSamples) {
                        break;
                    }
                }
                
                if (diskLoadedHist.size() >= desiredSamples) {
                    effectiveHist = diskLoadedHist;
                } else {
                    return false;
                }
            } else {
                return false;
            }
        }

        // XP cost disabled — rewinds do not require XP.

        SavedState target = null;
        Iterator<SavedState> it = effectiveHist.iterator();
        for (int i = 0; i < desiredSamples && it.hasNext(); i++) target = it.next();
        if (target == null) {
            return false;
        }

        // Edge case: Check if target position is valid (not in void/lava)
        if (target.pos.y < -64) {
            REWIND_IN_PROGRESS.remove(id);
            return false;
        }

        return finishRewind((ServerPlayer) player, target, fullScarletSet);
    }

    /** Safety-net cap for the (already day-collapsed) entries list; only matters for extreme edge cases. */
    private static final int MAX_TIMELINE_ENTRIES = com.timewarp.timewarp.network.TimelineDataPacket.MAX_ENTRIES;

    /**
     * Reduces the raw (10-second-interval) snapshot list to exactly one entry per in-game day: the
     * LAST snapshot recorded on that day. Only a day's last snapshot is ever a valid rewind target
     * (the GUI selects by day), so this is a lossless simplification for the GUI's purposes, and it
     * keeps the packet compact regardless of how densely snapshots were sampled.
     */
    private static List<com.timewarp.timewarp.network.TimelineDataPacket.SnapshotEntry> collapseToLastPerDay(
            List<com.timewarp.timewarp.network.TimelineDataPacket.SnapshotEntry> entries) {
        // entries is sorted oldest-first; re-inserting a key that's already present updates its
        // value but keeps its original (first-seen, i.e. oldest-day-first) position in a
        // LinkedHashMap, so scanning forward naturally leaves each day mapped to its LAST entry
        // while preserving ascending-day iteration order.
        LinkedHashMap<Long, com.timewarp.timewarp.network.TimelineDataPacket.SnapshotEntry> lastOfDay = new LinkedHashMap<>();
        for (com.timewarp.timewarp.network.TimelineDataPacket.SnapshotEntry e : entries) {
            lastOfDay.put(Math.floorDiv(e.dayTime, 24000L), e);
        }
        return new ArrayList<>(lastOfDay.values());
    }

    /**
     * Evenly thins a list down to {@code max} entries, always keeping the first and last. Used as
     * a safety net for {@link #collapseToLastPerDay} in the extreme case of a world with more
     * distinct played days than the cap.
     */
    private static List<com.timewarp.timewarp.network.TimelineDataPacket.SnapshotEntry> capTimelineEntries(
            List<com.timewarp.timewarp.network.TimelineDataPacket.SnapshotEntry> entries, int max) {
        int n = entries.size();
        if (n <= max) {
            return entries;
        }
        List<com.timewarp.timewarp.network.TimelineDataPacket.SnapshotEntry> thinned = new ArrayList<>(max);
        for (int i = 0; i < max; i++) {
            int idx = (int) ((long) i * (n - 1) / (max - 1));
            thinned.add(entries.get(idx));
        }
        return thinned;
    }

    /**
     * Shared finishing sequence for a successful rewind: restores the chosen state, applies the
     * armor durability penalty, visual/sound feedback, status effects and cooldown bookkeeping.
     * Used by both the automatic (levels I-IV) and Timeline GUI (level V) rewind paths.
     * {@code fullScarletSet} must be evaluated by the caller BEFORE restoring, since it reflects
     * the armor the player was wearing at the moment of activation, not the restored/historical one.
     */
    private static boolean finishRewind(ServerPlayer player, SavedState target, boolean fullScarletSet) {
        UUID id = player.getUUID();
        ResourceLocation currentDim = player.level().dimension().location();

        // Edge case: Check if target dimension matches current dimension
        if (!target.dimension.equals(currentDim)) {
            REWIND_IN_PROGRESS.remove(id);
            return false;
        }

        String levelName = ((ServerLevel) player.level()).getServer().getWorldData().getLevelName();
        ResourceLocation dimensionType = player.level().dimensionType().effectsLocation();
        String currentWorldKey = levelName + "_" + dimensionType + "_" + currentDim;
        long now = player.level().getGameTime();
        String cooldownKey = getCooldownKey(player);

        ServerLevel level = (ServerLevel) player.level();

        // Mark rewind as in progress
        REWIND_IN_PROGRESS.add(id);

        // Restore complete state (position, health, food, xp, inventory)
        try {
            target.restore(player);
        } catch (Throwable t) {
            TimeWarp.LOGGER.error("TimeWarp.finishRewind: exception while restoring state for {}: {}", player.getName().getString(), t.toString(), t);
            REWIND_IN_PROGRESS.remove(id);
            // No chat spam for restore errors.
            return false;
        }

        // Apply armor durability penalty as cost for Time Warp activation
        // Reduce each armor piece to half of its current durability
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.ARMOR) {
                ItemStack armorPiece = player.getItemBySlot(slot);
                if (!armorPiece.isEmpty() && armorPiece.isDamageableItem()) {
                    int maxDamage = armorPiece.getMaxDamage();
                    int currentDamage = armorPiece.getDamageValue();
                    int currentDurability = maxDamage - currentDamage;

                    // Calculate half of current durability (minimum 1)
                    int halfDurability = Math.max(1, currentDurability / 2);
                    int newDamage = maxDamage - halfDurability;

                    if (newDamage > currentDamage) {
                        // Apply damage directly via NBT to ensure it works
                        CompoundTag tag = armorPiece.getOrCreateTag();
                        tag.putInt("Damage", newDamage);
                    }
                }
            }
        }

        // Visual/sound feedback
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY()+1, player.getZ(), 300, 1,1,1,0.5);
        level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY()+1, player.getZ(), 150, 0.8,0.8,0.8,0.1);
        level.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.BEACON_POWER_SELECT, net.minecraft.sounds.SoundSource.PLAYERS, 3F, 0.7F);

        // Apply effects. Limit Absorption to at most 2 (amplifier 1) and give short regen/resistance
        int absorptionDuration = 200; // 10s
        int absorptionAmp = 1; // Absorption II (max)
        if (fullScarletSet) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1, false, false)); // moderate regen
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, absorptionDuration, absorptionAmp));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
        } else {
            int resistTime = 100;
            int resistAmp = 1;
            int regenTime = 200;
            int regenAmp = 1;
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, resistTime, resistAmp));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, regenTime, regenAmp));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, absorptionDuration, absorptionAmp));
        }

        long cooldown = TimeWarpConfig.COOLDOWN_MINUTES.get() * 60L * 20L;
        String cooldownLengthKey = getCooldownLengthKey(player);

        // Apply native item cooldown to every equipped/held piece with TimeWarp on it —
        // armor, main hand, and off hand alike (the enchantment isn't armor-exclusive).
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack equipped = player.getItemBySlot(slot);
            if (!equipped.isEmpty()) {
                int enchantLevel = getEnchantmentLevel(equipped, player.level());
                if (enchantLevel > 0) {
                    player.getCooldowns().addCooldown(equipped.getItem(), (int) cooldown);
                }
            }
        }

        // Also apply it to a dedicated marker item (not tied to whichever armor set is worn) so the
        // client-side HUD status icon can read a single, consistent cooldown regardless of gear.
        player.getCooldowns().addCooldown(TimeWarpItems.TIMEWARP_CORE.get(), (int) cooldown);

        // Save cooldown to encrypted disk storage (world-specific)
        CooldownStorage cooldownStorage = TimeWarp.getCooldownStorage();
        if (cooldownStorage != null) {
            cooldownStorage.saveCooldown(currentWorldKey, player.getUUID(), now + cooldown, cooldown);
        }

        // Also save to player persistent data for backwards compatibility
        try {
            CompoundTag ptag = player.getPersistentData();
            ptag.putLong(cooldownKey, now + cooldown);
            ptag.putLong(cooldownLengthKey, cooldown);
        } catch (Throwable t) {
            // Silently fail
        }

        // Persist cooldown into player's capability and world data so it survives logout/login/server stop
        try {
            player.getCapability(TimeWarpProvider.CAP).ifPresent(cap -> {
                cap.setCooldownEnd(now + cooldown);
                cap.updateBossBar(player);
            });
        } catch (Throwable t) {
            // Silently fail
        }

        // Persist remaining ticks to player persistent data
        try {
            CompoundTag ptag = player.getPersistentData();
            long remaining = cooldown;
            ptag.putLong("TimeWarpCooldownRemaining", remaining);
        } catch (Throwable t) {
            // Silently fail
        }

        // Clear rewind in progress flag
        REWIND_IN_PROGRESS.remove(id);

        return true;
    }

    /**
     * Called when the player confirms a target moment in the Timeline GUI (TimeWarp enchant level V).
     * Looks up the exact snapshot by timestamp (in-memory history first, then encrypted disk storage)
     * and restores it. If the chosen moment can no longer be found (pruned, desynced, dimension
     * changed while the GUI was open, ...) the grace period ends and the postponed fatal blow lands,
     * mirroring TimelineCancelPacket's behaviour.
     */
    public static boolean confirmTimelineRewind(ServerPlayer player, long timestamp) {
        if (player.level().isClientSide()) return false;
        UUID id = player.getUUID();

        if (REWIND_IN_PROGRESS.contains(id)) {
            return false;
        }

        TimelineSelection pending = TIMELINE_SELECTIONS.get(id);
        if (pending == null || !pending.dimension().equals(player.level().dimension().location())
                || !pending.allowedTimes().contains(timestamp)) return false;
        TIMELINE_SELECTIONS.remove(id);

        ResourceLocation currentDim = player.level().dimension().location();
        String levelName = ((ServerLevel) player.level()).getServer().getWorldData().getLevelName();
        ResourceLocation dimensionType = player.level().dimensionType().effectsLocation();
        String currentWorldKey = levelName + "_" + dimensionType + "_" + currentDim;

        SavedState target = null;

        // Fast path: still in the short in-memory history buffer
        Deque<SavedState> hist = HISTORY.get(id);
        if (hist != null) {
            for (SavedState state : hist) {
                if (state.savedTime == timestamp && state.dimension.equals(currentDim) && state.worldKey.equals(currentWorldKey)) {
                    target = state;
                    break;
                }
            }
        }

        // Fall back to encrypted disk storage (long-term history)
        if (target == null) {
            SnapshotStorage storage = TimeWarp.getSnapshotStorage();
            if (storage != null) {
                CompoundTag nbt = storage.loadSnapshot(currentWorldKey, id, timestamp);
                if (nbt != null) {
                    SavedState diskState = new SavedState(nbt);
                    if (diskState.dimension.equals(currentDim) && diskState.worldKey.equals(currentWorldKey)) {
                        target = diskState;
                    }
                }
            }
        }

        if (target == null) {
            // The chosen moment is gone: the grace period is over, apply the fatal hit that the
            // Timeline GUI had postponed (same mechanism as TimelineCancelPacket).
            applyPostponedDeath(player);
            player.displayClientMessage(Component.translatable("timewarp.message.timeline_rewind_failed"), true);
            return false;
        }

        boolean fullScarletSet = isFullScarletSet(player);
        boolean success = finishRewind(player, target, fullScarletSet);
        if (success) {
            player.displayClientMessage(Component.translatable("timewarp.message.timeline_rewound"), true);
        }
        return success;
    }


    public static void cancelTimelineRewind(ServerPlayer player) {
        TimelineSelection pending = TIMELINE_SELECTIONS.remove(player.getUUID());
        if (pending != null) applyPostponedDeath(player);
    }

    private static void applyPostponedDeath(ServerPlayer player) {
        player.getPersistentData().putBoolean("DeathPreventionProcessed", true);
        player.kill();
    }

    public static void expireTimelineSelection(ServerPlayer player) {
        TimelineSelection pending = TIMELINE_SELECTIONS.get(player.getUUID());
        if (pending != null && (player.level().getGameTime() >= pending.expiresAt()
                || !pending.dimension().equals(player.level().dimension().location()))) {
            cancelTimelineRewind(player);
        }
    }

    public static void savePlayerState(Player player) {
        if (player.level().isClientSide()) return;
        
        // Optimization: Only save state if player has TimeWarp enchantment
        if (!hasAnyEnchant(player)) {
            return;
        }
        
        // Optimization: Only save state if player is wearing full armor set
        if (!hasFullArmorSet(player)) {
            return;
        }
        
        UUID id = player.getUUID();
        Deque<SavedState> q = HISTORY.computeIfAbsent(id, k -> new ArrayDeque<>());
        ResourceLocation currentDim = player.level().dimension().location();
        // Calculate current world key the same way as in SavedState
        String levelName = ((ServerLevel) player.level()).getServer().getWorldData().getLevelName();
        ResourceLocation dimensionType = player.level().dimensionType().effectsLocation();
        String currentWorldKey = levelName + "_" + dimensionType + "_" + currentDim;
        
        // Clear history if player changed dimension OR world
        if (!q.isEmpty()) {
            ResourceLocation lastDim = q.peekFirst().dimension;
            String lastWorldKey = q.peekFirst().worldKey;
            if (!lastDim.equals(currentDim) || !lastWorldKey.equals(currentWorldKey)) {
                q.clear();
                // Immediately save current state as the first sample in the new dimension/world
                q.addFirst(new SavedState(player));
                return;
            }
        }
        
        long now = player.level().getGameTime();
        // Only sample at SAMPLE_INTERVAL_SECONDS intervals to save memory and meet the "every 10s" requirement
        if (!q.isEmpty()) {
            long lastSaved = q.peekFirst().savedTime;
            if (now - lastSaved < SAMPLE_INTERVAL_SECONDS * 20L) return; // not enough time has passed since last sample
        }
        q.addFirst(new SavedState(player));
        
        // Also save to encrypted disk storage
        SnapshotStorage storage = TimeWarp.getSnapshotStorage();
        if (storage != null) {
            CompoundTag nbt = q.peekFirst().toNBT();
            storage.saveSnapshot(currentWorldKey, player.getUUID(), now, nbt);
        }
        // maxSize in samples. Keep at least 2 samples and at most twice the rewind window (in samples)
        int maxSamples = Math.max(2, ((TimeWarpConfig.REWIND_SECONDS.get() + SAMPLE_INTERVAL_SECONDS - 1) / SAMPLE_INTERVAL_SECONDS) * 2);
        if (q.size() > maxSamples) q.pollLast();
    }
    
    /**
     * Cleanup history for offline players to free memory
     * Call this periodically (e.g., every 5 minutes)
     */
    public static void cleanupOfflineHistory() {
        Iterator<Map.Entry<UUID, Deque<SavedState>>> it = HISTORY.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Deque<SavedState>> entry = it.next();
            Deque<SavedState> history = entry.getValue();
            
            // Remove empty history entries
            if (history.isEmpty()) {
                it.remove();
            }
        }
    }

    public static void updateBossBars(ServerLevel level) {
        long now = level.getGameTime();
        for (Iterator<Map.Entry<UUID, ServerBossEvent>> it = BOSSBARS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, ServerBossEvent> e = it.next();
            UUID id = e.getKey();
            ServerBossEvent bar = e.getValue();

            // Check if player has any active cooldown in the current world
            Long endTime = null;
            long total = 6000L;
            
            // Calculate current world key
            String levelName = level.getServer().getWorldData().getLevelName();
            ResourceLocation dimensionType = level.dimensionType().effectsLocation();
            ResourceLocation currentDim = level.dimension().location();
            String worldKey = levelName + "_" + dimensionType + "_" + currentDim;
            
            // First try to load from world-specific encrypted storage
            CooldownStorage cooldownStorage = TimeWarp.getCooldownStorage();
            if (cooldownStorage != null) {
                CompoundTag tag = cooldownStorage.loadCooldown(worldKey, id);
                if (tag != null) {
                    long cdEndTime = tag.getLong("CooldownEnd");
                    if (cdEndTime > now) {
                        endTime = cdEndTime;
                        total = tag.getLong("CooldownLength");
                    }
                }
            }
            
            // Fall back to player persistent data for backwards compatibility
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (endTime == null && p != null) {
                try {
                    CompoundTag ptag = p.getPersistentData();
                    // Check all cooldown keys for this player
                    for (String key : ptag.getAllKeys()) {
                        if (key.startsWith("timewarp_cooldown_" + id.toString())) {
                            long cdEndTime = ptag.getLong(key);
                            if (cdEndTime > now) {
                                endTime = cdEndTime;
                                String lengthKey = key.replace("timewarp_cooldown_", "timewarp_cooldown_length_");
                                total = ptag.getLong(lengthKey);
                                break;
                            }
                        }
                    }
                } catch (Throwable t) {
                    // Silently fail
                }
            }
            
            if (endTime == null) {
                if (p != null) {
                    p.connection.send(ClientboundBossEventPacket.createRemovePacket(bar.getId()));
                }
                it.remove();
                continue;
            }

            long remainingTicks = endTime - now;
            float progress = remainingTicks / (float) total;
            bar.setProgress(Math.max(0f, progress));

            int totalSec = (int) (remainingTicks / 20);
            int min = totalSec / 60;
            int sec = totalSec % 60;
            bar.setName(Component.translatable("timewarp.bossbar.cooldown", String.format("%d:%02d", min, sec)));

            if (p != null) {
                p.removeEffect(MobEffects.ABSORPTION);
                if (progress > 0) {
                    p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, (int)remainingTicks + 20, 1, false, false));
                }
            }
        }
    }

    public static void clearBossBarFor(java.util.UUID id) {
        ServerBossEvent bar = BOSSBARS.remove(id);
        // Note: Cannot remove cooldowns from player data here without player reference
        // Cooldowns will be cleaned up naturally when they expire
        if (bar != null) {
            // We cannot directly remove player here without player reference; removal packet is sent on logout by caller
        }
    }

    public static void addBossBarForPlayer(ServerPlayer p) {
        ServerBossEvent bar = BOSSBARS.get(p.getUUID());
        if (bar != null) {
            bar.addPlayer(p);
            p.connection.send(ClientboundBossEventPacket.createAddPacket(bar));
        }
    }

    public static void removeBossBarForPlayer(ServerPlayer p) {
        ServerBossEvent bar = BOSSBARS.remove(p.getUUID());
        // Remove all cooldowns for this player across all worlds from player data
        UUID id = p.getUUID();
        try {
            CompoundTag ptag = p.getPersistentData();
            for (String key : ptag.getAllKeys()) {
                if (key.startsWith("timewarp_cooldown_" + id.toString()) || key.startsWith("timewarp_cooldown_length_" + id.toString())) {
                    ptag.remove(key);
                }
            }
        } catch (Throwable t) {
            // Silently fail
        }
        if (bar != null) {
            p.connection.send(ClientboundBossEventPacket.createRemovePacket(bar.getId()));
        }
    }

    // Diagnostics helpers for auto-rewind
    public static int getHistorySize(Player player) {
        if (player.level().isClientSide()) return 0;
        Deque<SavedState> q = HISTORY.get(player.getUUID());
        return q == null ? 0 : q.size();
    }

    public static boolean hasFullArmorSet(Player player) {
        for (ItemStack armor : player.getInventory().armor) {
            if (armor.isEmpty() || !(armor.getItem() instanceof ArmorItem)) {
                return false;
            }
        }
        return true;
    }

    public static boolean isFullScarletSet(Player player) {
        for (ItemStack armor : player.getInventory().armor) {
            if (!(armor.getItem() instanceof ArmorItem ai
                    && ai.getMaterial() == com.timewarp.timewarp.init.TimeWarpArmorMaterials.CHRONO)) {
                return false;
            }
        }
        return true;
    }

    public static boolean hasAnyEnchant(Player player) {
        for (ItemStack armor : player.getInventory().armor) {
            int level = getEnchantmentLevel(armor, player.level());
            if (level > 0) {
                return true;
            }
        }
        if (getEnchantmentLevel(player.getMainHandItem(), player.level()) > 0) return true;
        if (getEnchantmentLevel(player.getOffhandItem(), player.level()) > 0) return true;
        return false;
    }

    public static long getCooldownRemainingTicks(Player player) {
        String cooldownKey = getCooldownKey(player);
        long now = player.level().getGameTime();
        long cd = 0L;
        
        // First try to load from world-specific encrypted storage
        CooldownStorage cooldownStorage = TimeWarp.getCooldownStorage();
        if (cooldownStorage != null && !player.level().isClientSide()) {
            String levelName = ((ServerLevel) player.level()).getServer().getWorldData().getLevelName();
            ResourceLocation dimensionType = player.level().dimensionType().effectsLocation();
            ResourceLocation currentDim = player.level().dimension().location();
            String worldKey = levelName + "_" + dimensionType + "_" + currentDim;
            
            CompoundTag tag = cooldownStorage.loadCooldown(worldKey, player.getUUID());
            if (tag != null) {
                cd = tag.getLong("CooldownEnd");
            }
        }
        
        // Fall back to player persistent data for backwards compatibility
        if (cd == 0L && player instanceof ServerPlayer sp) {
            try {
                CompoundTag ptag = sp.getPersistentData();
                cd = ptag.getLong(cooldownKey);
            } catch (Throwable t) {
                // Silently fail
            }
        }
        return Math.max(0L, cd - now);
    }

    /**
     * Returns age in seconds of the most recent saved state (or -1 if none).
     */
    public static long getLatestSavedAgeSeconds(Player player) {
        if (player.level().isClientSide()) return -1;
        Deque<SavedState> q = HISTORY.get(player.getUUID());
        if (q == null || q.isEmpty()) return -1;
        long now = player.level().getGameTime();
        long saved = q.peekFirst().savedTime;
        return (now - saved) / 20L;
    }

    /**
     * Returns the game tick of the latest saved state, or -1 if none.
     */
    public static long getLatestSavedTick(Player player) {
        if (player.level().isClientSide()) return -1;
        Deque<SavedState> q = HISTORY.get(player.getUUID());
        if (q == null || q.isEmpty()) return -1;
        return q.peekFirst().savedTime;
    }

    /**
     * Clears the history for a specific player (used when changing worlds/dimensions)
     */
    public static void clearHistoryForPlayer(UUID playerId) {
        Deque<SavedState> q = HISTORY.remove(playerId);
        if (q != null) {
            q.clear();
        }
    }
}
