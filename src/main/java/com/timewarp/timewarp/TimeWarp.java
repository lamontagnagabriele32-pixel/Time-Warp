package com.timewarp.timewarp;

import com.timewarp.timewarp.enchantment.TimeWarpEnchantment;
import com.timewarp.timewarp.init.TimeWarpArmorMaterials;
import com.timewarp.timewarp.init.TimeWarpEnchantments;
import com.timewarp.timewarp.init.TimeWarpItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraft.world.level.Level;

@Mod(TimeWarp.MODID)
public class TimeWarp {
    public static final String MODID = "timewarp";

    public static final net.minecraft.sounds.SoundEvent getNostalgiaLoopSound() {
        return net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(MODID, "nostalgia.loop"));
    }

    public static final Logger LOGGER = LogManager.getLogger();

    private static boolean optifinePresent = false;
    private static boolean gravestoneModPresent = false;
    private static SnapshotStorage snapshotStorage = null;
    private static CooldownStorage cooldownStorage = null;


    public static boolean isOptifinePresent() {
        return optifinePresent;
    }

    public static boolean isGravestoneModPresent() {
        return gravestoneModPresent;
    }

    private static boolean checkOptifinePresent() {
        try {
            Class.forName("net.optifine.Config");
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }

    private static boolean checkGravestoneModPresent() {
        // Check for common gravestone mod classes
        String[] gravestoneClasses = {
            "net.blay09.mods.gravestone.GravestoneMod",
            "com.cleverpumpkintech.gravestone.GravestoneMod",
            "me.djtheredstoned.dev.gravestone.GravestoneMod",
            "com.mrbysco.gravestone.GravestoneMod"
        };
        
        for (String className : gravestoneClasses) {
            try {
                Class.forName(className);
                return true;
            } catch (ClassNotFoundException ignored) {
                // Continue checking other classes
            }
        }
        return false;
    }

    private static final String PROTOCOL_VERSION = "2";
    public static final SimpleChannel NETWORK = NetworkRegistry.newSimpleChannel(
        ResourceLocation.fromNamespaceAndPath(MODID, "main"),
        () -> PROTOCOL_VERSION,
        PROTOCOL_VERSION::equals,
        PROTOCOL_VERSION::equals
    );

    public TimeWarp() {
        optifinePresent = checkOptifinePresent();
        gravestoneModPresent = checkGravestoneModPresent();
        
        if (optifinePresent) {
            LOGGER.warn("[TimeWarp] OptiFine detected. TimeWarp animations will be disabled to prevent crashes.");
        } else {
        }

        
        if (gravestoneModPresent) {
            LOGGER.info("[TimeWarp] Gravestone mod detected. Auto-rewind behavior may be adjusted for compatibility.");
        }

        @SuppressWarnings("deprecation")
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        com.timewarp.timewarp.init.VoidTerrainBlocks.register();
        com.timewarp.timewarp.init.TimeWarpFeatures.FEATURES.register(modBus);
        TimeWarpItems.ITEMS.register(modBus);
        com.timewarp.timewarp.init.TimeWarpStructures.register(modBus);
        com.timewarp.timewarp.init.TimeWarpBlocks.BLOCKS.register(modBus);
        com.timewarp.timewarp.init.TimeWarpEntities.ENTITIES.register(modBus);
        TimeWarpEnchantments.ENCHANTMENTS.register(modBus);
        com.timewarp.timewarp.init.TimeWarpEffects.EFFECTS.register(modBus);
        TimeWarpLootModifiers.GLM.register(modBus);
        com.timewarp.timewarp.init.TimeWarpTabs.TABS.register(modBus);

        // 3.0.0 — Temporal Technology update
        com.timewarp.timewarp.init.TimeWarpBlockEntities.BLOCK_ENTITIES.register(modBus);
        com.timewarp.timewarp.init.TimeWarpRecipes.RECIPE_SERIALIZERS.register(modBus);
        com.timewarp.timewarp.init.TimeWarpMenus.MENUS.register(modBus);
        com.timewarp.timewarp.init.TimeWarpParticles.PARTICLE_TYPES.register(modBus);
        com.timewarp.timewarp.init.TimeWarpSounds.SOUNDS.register(modBus);




        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, TimeWarpConfig.GENERAL_SPEC);

        modBus.addListener(this::commonSetup);

        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new com.timewarp.timewarp.world.WorldGenHandler());
        MinecraftForge.EVENT_BUS.register(com.timewarp.timewarp.world.BreakEventHandler.class);
        MinecraftForge.EVENT_BUS.register(SpaceEnchantEvents.class);
        MinecraftForge.EVENT_BUS.addListener(com.timewarp.timewarp.command.TimeWarpCommands::register);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStarted);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerRespawn);
    }

    private void onServerStarted(final net.minecraftforge.event.server.ServerStartedEvent event) {
        var server = event.getServer();
        server.execute(() -> {
            try {
                var overworld = server.getLevel(Level.OVERWORLD);
                if (overworld == null) return;
                BlockPos spawn = overworld.getSharedSpawnPos();
                LOGGER.info("[TimeWarp] Server started, spawn at {}", spawn);
                
                // Initialize snapshot storage using the world's actual save directory,
                // resolved via Forge's own API (correct for singleplayer, dedicated servers,
                // custom level-name configs, etc.) instead of guessing a path from the display name.
                java.nio.file.Path worldSaveDir = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT);
                
                snapshotStorage = new SnapshotStorage(worldSaveDir);
                cooldownStorage = new CooldownStorage(worldSaveDir);
                LOGGER.info("[TimeWarp] Snapshot storage initialized at {}", snapshotStorage.getSnapshotDirectory());
                LOGGER.info("[TimeWarp] Cooldown storage initialized at {}", cooldownStorage.getCooldownDirectory());
            } catch (Exception ex) {
                LOGGER.error("[TimeWarp] Error in onServerStarted", ex);
            }
        });
    }
    
    public static SnapshotStorage getSnapshotStorage() {
        return snapshotStorage;
    }
    
    public static CooldownStorage getCooldownStorage() {
        return cooldownStorage;
    }
    
    private void onPlayerRespawn(final net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp)) return;
        
        // Restore item cooldowns from encrypted storage
        CooldownStorage storage = getCooldownStorage();
        if (storage == null) return;
        
        try {
            // Calculate current world key
            String levelName = ((net.minecraft.server.level.ServerLevel) sp.level()).getServer().getWorldData().getLevelName();
            net.minecraft.resources.ResourceLocation dimensionType = sp.level().dimensionType().effectsLocation();
            net.minecraft.resources.ResourceLocation currentDim = sp.level().dimension().location();
            String worldKey = levelName + "_" + dimensionType + "_" + currentDim;
            
            net.minecraft.nbt.CompoundTag tag = storage.loadCooldown(worldKey, sp.getUUID());
            if (tag != null) {
                long cooldownEnd = tag.getLong("CooldownEnd");
                long cooldownLength = tag.getLong("CooldownLength");
                long now = sp.level().getGameTime();
                long remaining = cooldownEnd - now;
                
                if (remaining > 0) {
                    // Restore cooldown to armor pieces with TimeWarp enchantment
                    for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
                        if (slot.getType() == net.minecraft.world.entity.EquipmentSlot.Type.ARMOR) {
                            net.minecraft.world.item.ItemStack armorPiece = sp.getItemBySlot(slot);
                            if (!armorPiece.isEmpty()) {
                                int enchantLevel = com.timewarp.timewarp.enchantment.TimeWarpEnchantment.getEnchantmentLevel(armorPiece, sp.level());
                                if (enchantLevel > 0) {
                                    sp.getCooldowns().addCooldown(armorPiece.getItem(), (int) remaining);
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception ex) {
            LOGGER.error("[TimeWarp] Error restoring cooldowns on respawn for player {}", sp.getUUID(), ex);
        }
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(com.timewarp.timewarp.advancement.SimpleEventTrigger::register);
        event.enqueueWork(() -> {
            if (net.minecraftforge.fml.ModList.get().isLoaded("terrablender")) {
                com.timewarp.timewarp.worldgen.VoidCavesRegion.register();
                com.timewarp.timewarp.worldgen.VoidMarchesRegion.register();
            }
        });

        NETWORK.registerMessage(0,
            com.timewarp.timewarp.network.RallentamentoKeyPacket.class,
            com.timewarp.timewarp.network.RallentamentoKeyPacket::encode,
            com.timewarp.timewarp.network.RallentamentoKeyPacket::new,
            com.timewarp.timewarp.network.RallentamentoKeyPacket::handle,
            java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER));
        NETWORK.registerMessage(1,
            com.timewarp.timewarp.network.AreaAbilityPacket.class,
            com.timewarp.timewarp.network.AreaAbilityPacket::encode,
            com.timewarp.timewarp.network.AreaAbilityPacket::new,
            com.timewarp.timewarp.network.AreaAbilityPacket::handle,
            java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER));
        NETWORK.registerMessage(2,
            com.timewarp.timewarp.network.TimelineDataPacket.class,
            com.timewarp.timewarp.network.TimelineDataPacket::encode,
            com.timewarp.timewarp.network.TimelineDataPacket::new,
            com.timewarp.timewarp.network.TimelineDataPacket::handle,
            java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT));
        NETWORK.registerMessage(3,
            com.timewarp.timewarp.network.TimelineCancelPacket.class,
            com.timewarp.timewarp.network.TimelineCancelPacket::encode,
            com.timewarp.timewarp.network.TimelineCancelPacket::new,
            com.timewarp.timewarp.network.TimelineCancelPacket::handle,
            java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER));
        NETWORK.registerMessage(4,
            com.timewarp.timewarp.network.TimelineConfirmPacket.class,
            com.timewarp.timewarp.network.TimelineConfirmPacket::encode,
            com.timewarp.timewarp.network.TimelineConfirmPacket::new,
            com.timewarp.timewarp.network.TimelineConfirmPacket::handle,
            java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER));
        NETWORK.registerMessage(5,
            com.timewarp.timewarp.network.TemporalizeRequestPacket.class,
            com.timewarp.timewarp.network.TemporalizeRequestPacket::encode,
            com.timewarp.timewarp.network.TemporalizeRequestPacket::new,
            com.timewarp.timewarp.network.TemporalizeRequestPacket::handle,
            java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER));
        NETWORK.registerMessage(6,
            com.timewarp.timewarp.network.PlayerActionAnimation.class,
            com.timewarp.timewarp.network.PlayerActionAnimation::encode,
            com.timewarp.timewarp.network.PlayerActionAnimation::new,
            com.timewarp.timewarp.network.PlayerActionAnimation::handle,
            java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT));
    }

    @SubscribeEvent
    public void onPlayerTracking(net.minecraftforge.event.entity.player.PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer observer
                && event.getTarget() instanceof net.minecraft.server.level.ServerPlayer actor) {
            com.timewarp.timewarp.network.PlayerActionAnimation.sendCurrent(actor, observer);
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            TimeWarpEnchantment.cancelTimelineRewind(player);
            com.timewarp.timewarp.network.RallentamentoKeyPacket.cancel(player);
            com.timewarp.timewarp.network.PlayerActionAnimation.clear(player);
        }
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (player.getHealth() - event.getAmount() <= 0) {
                // Check if keepInventory is enabled - skip rewind to avoid conflicts
                if (player.level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY)) {
                    return;
                }
                
                // Check if player is already invulnerable or in a death-preventing state
                if (player.isInvulnerable() || player.getAbilities().invulnerable) {
                    return;
                }
                
                if (!TimeWarpEnchantment.hasFullArmorSet(player)) return;
                if (!TimeWarpEnchantment.hasAnyEnchant(player)) return;
                
                // Check if player is already being processed by another death prevention mod
                // This helps avoid conflicts with mods like PlayerRevive, Gravestone, etc.
                if (player.getPersistentData().contains("DeathPreventionProcessed")) {
                    return;
                }
                
                // Let tryRewind handle the level-based logic (including Level V GUI)
                // Pass the enchantment level so it can determine the behavior
                int enchantLevel = TimeWarpEnchantment.getMaxTimeWarpLevel(player);
                int baseSeconds = TimeWarpEnchantment.getRewindSecondsForLevel(enchantLevel);
                
                // Scarlet set bonus: minimum 20 seconds for levels I-IV
                boolean fullScarletSet = TimeWarpEnchantment.isFullScarletSet(player);
                if (fullScarletSet && enchantLevel < 5) {
                    baseSeconds = Math.max(baseSeconds, 20);
                }
                
                if (TimeWarpEnchantment.tryRewind(player, event.getSource(), baseSeconds, enchantLevel)) {
                    event.setCanceled(true);
                    // Mark as processed to prevent other death prevention mods from interfering
                    player.getPersistentData().putBoolean("DeathPreventionProcessed", true);
                }
            }
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof net.minecraft.server.level.ServerPlayer actor) {
            com.timewarp.timewarp.network.RallentamentoKeyPacket.tick(actor);
            com.timewarp.timewarp.network.PlayerActionAnimation.tick(actor);
        }
        if (event.phase == TickEvent.Phase.END
                && !event.player.level().isClientSide
                && event.player.tickCount % 20 == 0) {

            Player p = event.player;
            if (p instanceof net.minecraft.server.level.ServerPlayer player) {
                TimeWarpEnchantment.expireTimelineSelection(player);
            }
            
            // Clear death prevention flag periodically to prevent it from being stuck
            // This ensures the flag doesn't persist indefinitely
            if (p.tickCount % 200 == 0) { // Every 10 seconds
                p.getPersistentData().remove("DeathPreventionProcessed");
            }
            
            boolean fullScarlet = true;
            boolean fullVoidscarlet = true;
            for (var stack : p.getInventory().armor) {
                if (!(stack.getItem() instanceof ArmorItem ai
                        && ai.getMaterial() == TimeWarpArmorMaterials.CHRONO)) {
                    fullScarlet = false;
                }
                if (!(stack.getItem() instanceof ArmorItem ai
                        && ai.getMaterial() == TimeWarpArmorMaterials.VOIDSCARLET)) {
                    fullVoidscarlet = false;
                }
            }
            if (fullScarlet || fullVoidscarlet) {
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0, false, false));
                if (p.isShiftKeyDown()) {
                    p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8))
                        .stream()
                        .filter(e -> e != p && !(e instanceof Player))
                        .forEach(e -> e.addEffect(new MobEffectInstance(
                                MobEffects.MOVEMENT_SLOWDOWN, 20, 1, false, false)));
                    if (p.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.REVERSE_PORTAL,
                                p.getX(), p.getY() + 1, p.getZ(), 30, 1, 1, 1, 0.1);
                    }
                }
            }
            TimeWarpEnchantment.savePlayerState(p);
            if (p.level() instanceof ServerLevel sl) {
                TimeWarpEnchantment.updateBossBars(sl);
            }
        }
    }
}
