package com.timewarp.timewarp;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraft.nbt.CompoundTag;
import com.timewarp.timewarp.init.TimeWarpArmorMaterials;
import com.timewarp.timewarp.init.TimeWarpEnchantments;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;
import java.util.UUID;
import java.util.Iterator;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = TimeWarp.MODID)
public class TimeWarpEvents {

    private static final ResourceLocation CAP_ID = ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "cap");

    private static final Set<UUID> pendingBossRestore = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> forcedSpawnAtStart = ConcurrentHashMap.newKeySet();

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent event) {
        if (event.getObject() instanceof Entity entity && entity instanceof Player) {
            event.addCapability(CAP_ID, new TimeWarpProvider());
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.side.isServer() && event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer sp) {
            sp.getCapability(TimeWarpProvider.CAP).ifPresent(cap -> cap.tick(sp));
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            if (player instanceof ServerPlayer sp) {
                TimeWarp.LOGGER.info("TimeWarp.onDeath: player {} died in dimension {}", player.getName().getString(), player.level().dimension().location());
                
                if (!com.timewarp.timewarp.enchantment.TimeWarpEnchantment.hasFullArmorSet(player)) {
                    TimeWarp.LOGGER.info("TimeWarp.onDeath: player {} is not wearing a full armor set, skipping auto-rewind", player.getName().getString());
                    return;
                }

                boolean hasEnchant = com.timewarp.timewarp.enchantment.TimeWarpEnchantment.hasAnyEnchant(player);
                boolean fullScarletSet = com.timewarp.timewarp.enchantment.TimeWarpEnchantment.isFullScarletSet(player);

                if (!hasEnchant) {
                    TimeWarp.LOGGER.info("TimeWarp.onDeath: player {} has no Time Warp enchant on any armor piece, skipping auto-rewind", player.getName().getString());
                    return;
                }

                int desiredSeconds = 10;
                if (fullScarletSet) {
                    desiredSeconds *= 2;
                }
                TimeWarp.LOGGER.info("TimeWarp.onDeath: attempting automatic rewind for {} in dimension {} (desiredSeconds={})", player.getName().getString(), player.level().dimension().location(), desiredSeconds);

                int hist = com.timewarp.timewarp.enchantment.TimeWarpEnchantment.getHistorySize(player);
                long histSeconds = (long) hist * com.timewarp.timewarp.enchantment.TimeWarpEnchantment.SAMPLE_INTERVAL_SECONDS;
                long cooldown = com.timewarp.timewarp.enchantment.TimeWarpEnchantment.getCooldownRemainingTicks(player);

                TimeWarp.LOGGER.info("TimeWarp.onDeath: history size={}, history seconds={}, cooldown ticks={}", hist, histSeconds, cooldown);

                boolean shouldForceRespawn = false;
                if (!TimeWarpConfig.AUTO_REWIND_ON_FATAL.get()) {
                    TimeWarp.LOGGER.info("TimeWarp.onDeath: auto_rewind_on_fatal disabled, skipping rewind for {}", player.getName().getString());
                    return;
                }
                
                // Check for gravestone mod compatibility
                if (TimeWarpConfig.DISABLE_AUTO_REWIND_WITH_GRAVESTONE.get() && TimeWarp.isGravestoneModPresent()) {
                    TimeWarp.LOGGER.info("TimeWarp.onDeath: gravestone mod detected and disable_auto_rewind_with_gravestone enabled, skipping auto-rewind for {}", player.getName().getString());
                    return;
                }
                if (histSeconds < desiredSeconds) {
                    TimeWarp.LOGGER.info("TimeWarp.onDeath: insufficient history for {} (has {}s, needs {}s)", player.getName().getString(), histSeconds, desiredSeconds);
                }
                if (cooldown > 0) {
                    TimeWarp.LOGGER.info("TimeWarp.onDeath: rewind on cooldown for {} ({} ticks remaining)", player.getName().getString(), cooldown);
                    shouldForceRespawn = true;
                }

                boolean rewound = com.timewarp.timewarp.enchantment.TimeWarpEnchantment.tryRewind(player, event.getSource(), desiredSeconds);
                if (rewound) {
                    event.setCanceled(true);
                    // Safety net: this handler runs on LivingDeathEvent, i.e. AFTER health already
                    // dropped to <= 0 (unlike TimeWarp.onLivingHurt, which cancels BEFORE damage is
                    // applied). Cancelling death does not by itself restore health - for levels I-IV
                    // tryRewind() already restored it synchronously, but for level V it only opens
                    // the Timeline GUI and returns, leaving health at 0 until the player confirms a
                    // moment. Without this, the player is left "alive" but visually/functionally at
                    // 0 HP (empty hearts) until they pick something in the GUI. Floor it to a safe
                    // minimum immediately so that never happens.
                    if (player.getHealth() <= 0.0F) {
                        player.setHealth(1.0F);
                    }
                    TimeWarp.LOGGER.info("TimeWarp: automatic rewind triggered by death for {} ({}s)", player.getName().getString(), desiredSeconds);
                    forcedSpawnAtStart.remove(player.getUUID());
                } else {
                    TimeWarp.LOGGER.info("TimeWarp.onDeath: automatic rewind did not occur for {}", player.getName().getString());
                    if (shouldForceRespawn) {
                        forcedSpawnAtStart.add(player.getUUID());
                        TimeWarp.LOGGER.info("TimeWarp: marked {} for forced respawn at world spawn after cooldown-death.", player.getName().getString());
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (forcedSpawnAtStart.remove(player.getUUID())) {
                if (player.getCommandSenderWorld() instanceof ServerLevel level) {
                    BlockPos spawn = level.getSharedSpawnPos();
                    player.teleportTo(spawn.getX() + 0.5, spawn.getY() + 1.0, spawn.getZ() + 0.5);
                    TimeWarp.LOGGER.info("TimeWarp: respawned {} at world spawn after cooldown-death.", player.getName().getString());
                }
            }
            if (player.getServer() != null) {
                player.getServer().execute(() -> player.getCapability(TimeWarpProvider.CAP).ifPresent(cap -> {
                    cap.updateBossBar(player);
                }));
            } else {
                player.getCapability(TimeWarpProvider.CAP).ifPresent(cap -> {
                    cap.updateBossBar(player);
                });
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getCapability(TimeWarpProvider.CAP).ifPresent(cap -> {
                CompoundTag nbt = cap.serializeNBT();
                CompoundTag ptag = player.getPersistentData();
                CompoundTag persisted = ptag.contains(Player.PERSISTED_NBT_TAG) ? ptag.getCompound(Player.PERSISTED_NBT_TAG) : new CompoundTag();

                // Rimuoviamo i vecchi tag per evitare conflitti e sovrascritture sporche inter-mondo
                persisted.remove("TimeWarpCap");
                persisted.remove("TimeWarpCooldownRemaining");

                long now = player.level().getGameTime();
                long remaining = Math.max(0L, cap.getCooldownEnd() - now);

                if (remaining > 0) {
                    persisted.putLong("TimeWarpCooldownRemaining", remaining);
                    persisted.put("TimeWarpCap", nbt);
                    pendingBossRestore.add(player.getUUID());

                    try {
                        if (player.level() instanceof ServerLevel lvl) {
                            TimeWarpSavedData sd = TimeWarpSavedData.get(lvl);
                            sd.putCooldown(player.getUUID(), cap.getCooldownEnd());
                        }
                    } catch (Throwable t) {
                        TimeWarp.LOGGER.debug("TimeWarpEvents.onPlayerLeave: failed to save to world data: {}", t.toString());
                    }
                }
                ptag.put(Player.PERSISTED_NBT_TAG, persisted);
            });
        }
    }

    // =========================================================================
    // FIX DEFINITIVO PER IL CAMBIO MONDO (Mondo A -> Mondo B)
    // All'accesso azzeriamo i rimasugli del cooldown persistente estraneo.
    // =========================================================================
    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CompoundTag ptag = player.getPersistentData();

            if (ptag.contains(Player.PERSISTED_NBT_TAG)) {
                CompoundTag persisted = ptag.getCompound(Player.PERSISTED_NBT_TAG);

                // CANCELLAZIONE DI EMERGENZA: Rimuoviamo i cooldown iniettati dal vecchio file .dat del Mondo A
                if (persisted.contains("TimeWarpCap")) {
                    persisted.remove("TimeWarpCap");
                }
                if (persisted.contains("TimeWarpCooldownRemaining")) {
                    persisted.remove("TimeWarpCooldownRemaining");
                }
                ptag.put(Player.PERSISTED_NBT_TAG, persisted);
            }

            // Forziamo il reset a 0 sulla Capability del Server Player appena entrato
            player.getCapability(TimeWarpProvider.CAP).ifPresent(cap -> {
                cap.setCooldownEnd(0L);
                cap.updateBossBar(player);
                TimeWarp.LOGGER.info("[TimeWarp] Ripulito con successo il Cooldown Fantasma dal server player {}!", player.getName().getString());
            });

            // Puliamo i fallback salvati nei dati globali del vecchio mondo
            try {
                if (player.level() instanceof ServerLevel lvl) {
                    TimeWarpSavedData sd = TimeWarpSavedData.get(lvl);
                    sd.removeCooldown(player.getUUID());
                }
            } catch (Throwable t) {
                TimeWarp.LOGGER.debug("TimeWarpEvents.onPlayerJoin: fallback data cleanup failed: {}", t.toString());
            }

            try {
                if (player.getServer() != null) {
                    player.getServer().execute(() -> player.getCapability(TimeWarpProvider.CAP).ifPresent(cap -> cap.updateBossBar(player)));
                }
            } catch (Throwable t) {
                TimeWarp.LOGGER.debug("TimeWarpEvents.onPlayerJoin: failed to schedule delayed bossbar update: {}", t.toString());
            }

            pendingBossRestore.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        try {
            var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server == null) return;
            var list = server.getPlayerList();
            for (Iterator<UUID> it = pendingBossRestore.iterator(); it.hasNext(); ) {
                UUID id = it.next();
                ServerPlayer p = list.getPlayer(id);
                if (p != null) {
                    p.getCapability(TimeWarpProvider.CAP).ifPresent(cap -> {
                        cap.updateBossBar(p);
                    });
                    it.remove();
                }
            }
        } catch (Throwable t) {
            TimeWarp.LOGGER.debug("TimeWarpEvents.serverTick: error processing pending boss restores: {}", t.toString());
        }
    }

    @SubscribeEvent
    public static void onVillagerTrades(net.minecraftforge.event.village.VillagerTradesEvent event) {
        if (!TimeWarpConfig.ENCHANT_VILLAGER_TRADE_ENABLED.get()) {
            return;
        }

        if (event.getType() == net.minecraft.world.entity.npc.VillagerProfession.LIBRARIAN) {
            var trades = event.getTrades();
            trades.get(3).add((merchant, random) -> {
                ItemStack book = new ItemStack(net.minecraft.world.item.Items.ENCHANTED_BOOK);
                net.minecraft.world.item.enchantment.EnchantmentHelper.setEnchantments(
                        java.util.Map.of(TimeWarpEnchantments.TIME_WARP.get(), 1), book);
                return new net.minecraft.world.item.trading.MerchantOffer(
                        book,
                        new ItemStack(net.minecraft.world.item.Items.EMERALD, TimeWarpConfig.ENCHANT_VILLAGER_EMERALD_COST.get()),
                        12,
                        1,
                        0.05F);
            });
        }
    }

    @SubscribeEvent
    public static void onAnvilUpdate(net.minecraftforge.event.AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (!left.isEmpty() && !right.isEmpty()) {
            if (right.getItem() == net.minecraft.world.item.Items.ENCHANTED_BOOK) {
                var ench = net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(right);
                if (ench.containsKey(TimeWarpEnchantments.TIME_WARP.get())) {
                    if (!TimeWarpEnchantments.TIME_WARP.get().canEnchant(left)) {
                        if (event.getPlayer() instanceof Player) {
                            Player player = (Player) event.getPlayer();
                            if (!player.level().isClientSide()) {
                                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("timewarp.message.invalid_item_for_enchant"));
                            }
                        }
                    }
                }
            }
        }
    }
}