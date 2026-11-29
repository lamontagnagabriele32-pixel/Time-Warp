package com.timewarp.timewarp.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.CommandNode;
import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.world.WorldGenHandler;
import com.timewarp.timewarp.TimeWarpConfig;
import com.timewarp.timewarp.worldgen.structure.SurfaceRuinPlacement;
import com.timewarp.timewarp.worldgen.structure.SurfaceRuinStructure;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceKeyArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.timewarp.timewarp.TimeWarpSavedData;
import net.minecraft.util.RandomSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.util.List;

public class TimeWarpCommands {
    private static final SimpleCommandExceptionType NOT_TIMEWARP_STRUCTURE = new SimpleCommandExceptionType(
            Component.translatable("timewarp.command.place.unknown"));

    // Register via MinecraftForge.EVENT_BUS.addListener( TimeWarpCommands::register )
    public static void register(RegisterCommandsEvent event) {
        var dispatcher = event.getDispatcher();
        var root = Commands.literal("timewarp");
        root.then(Commands.literal("place").requires(source -> source.hasPermission(2))
                .then(Commands.argument("structure", ResourceKeyArgument.key(Registries.STRUCTURE))
                        .executes(ctx -> placeSurfaceRuin(ctx, false, null))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> placeSurfaceRuin(ctx, true, null)))));

        // convertores command
        root.then(Commands.literal("convertores")
            .then(Commands.argument("radiusChunks", IntegerArgumentType.integer(1, 64))
                .executes(ctx -> runConvert(ctx, IntegerArgumentType.getInteger(ctx, "radiusChunks"))))
            .executes(ctx -> runConvert(ctx, 10))
        );

        // testdrops command
        root.then(Commands.literal("testdrops")
            .then(Commands.argument("fortune", IntegerArgumentType.integer(0, 255))
                .then(Commands.argument("samplesPerChunk", IntegerArgumentType.integer(1, 512))
                    .then(Commands.argument("radiusChunks", IntegerArgumentType.integer(1, 64))
                        .executes(ctx -> runTestDrops(ctx,
                            IntegerArgumentType.getInteger(ctx, "fortune"),
                            IntegerArgumentType.getInteger(ctx, "samplesPerChunk"),
                            IntegerArgumentType.getInteger(ctx, "radiusChunks")))))
                .executes(ctx -> runTestDrops(ctx, IntegerArgumentType.getInteger(ctx, "fortune"), 64, 3)))
            .executes(ctx -> runTestDrops(ctx, 0, 64, 3))
        );

        // simulate command: run many trials to estimate scarlet conversion probability
        root.then(Commands.literal("simulate")
            .then(Commands.argument("trials", IntegerArgumentType.integer(1, 20000))
                .then(Commands.argument("samplesPerChunk", IntegerArgumentType.integer(1, 4096))
                    .then(Commands.argument("radiusChunks", IntegerArgumentType.integer(1, 64))
                        .executes(ctx -> runSimulate(ctx,
                            IntegerArgumentType.getInteger(ctx, "trials"),
                            IntegerArgumentType.getInteger(ctx, "samplesPerChunk"),
                            IntegerArgumentType.getInteger(ctx, "radiusChunks"))))))
        );

        // debug: report Time Warp diagnostics for the executing player
        root.then(Commands.literal("status")
            .executes(ctx -> runStatus(ctx))
        );

        // debug: show saved cooldown in world data for executing player
        root.then(Commands.literal("saved")
            .executes(ctx -> {
                CommandSourceStack source = ctx.getSource();
                ServerPlayer player = source.getPlayer();
                if (player == null) { source.sendFailure(net.minecraft.network.chat.Component.translatable("timewarp.command.must_be_player")); return 0; }
                source.getServer().execute(() -> {
                    ServerLevel level = (ServerLevel) player.level();
                    TimeWarpSavedData sd = TimeWarpSavedData.get(level);
                    long stored = sd.getCooldown(player.getUUID());
                    long now = level.getGameTime();
                    if (stored > now) {
                        long remaining = stored - now;
                        source.sendSuccess(() -> net.minecraft.network.chat.Component.translatable("timewarp.command.saved_info", remaining/20, remaining%20), true);
                    } else {
                        source.sendSuccess(() -> net.minecraft.network.chat.Component.translatable("timewarp.command.saved_no"), true);
                    }
                });
                return 1;
            })
        );

        // debug: force-apply saved cooldown from world data for testing
        root.then(Commands.literal("restore")
            .executes(ctx -> {
                CommandSourceStack source = ctx.getSource();
                ServerPlayer player = source.getPlayer();
                if (player == null) { source.sendFailure(net.minecraft.network.chat.Component.translatable("timewarp.command.must_be_player")); return 0; }
                source.getServer().execute(() -> {
                    ServerLevel level = (ServerLevel) player.level();
                    TimeWarpSavedData sd = TimeWarpSavedData.get(level);
                    long stored = sd.getCooldown(player.getUUID());
                    long now = level.getGameTime();
                    if (stored > now) {
                        long remaining = stored - now;
                        player.getCapability(com.timewarp.timewarp.TimeWarpProvider.CAP).ifPresent(cap -> {
                            cap.setRemainingTicks(remaining, player);
                            cap.updateBossBar(player);
                        });
                        sd.removeCooldown(player.getUUID());
                        source.sendSuccess(() -> net.minecraft.network.chat.Component.translatable("timewarp.command.restore_done", remaining/20, remaining%20), true);
                    } else {
                        source.sendSuccess(() -> net.minecraft.network.chat.Component.translatable("timewarp.command.saved_no"), true);
                    }
                });
                return 1;
            })
        );

        // debug: force a rewind for the executing player for testing (optional seconds arg)
        root.then(Commands.literal("rewind")
            .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 600))
                .executes(ctx -> runRewind(ctx, IntegerArgumentType.getInteger(ctx, "seconds"))))
            .executes(ctx -> runRewind(ctx, TimeWarpConfig.REWIND_SECONDS.get()))
        );
/*         root.then(Commands.literal("nostalgia")
            .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                .executes(ctx -> runNostalgia(ctx, IntegerArgumentType.getInteger(ctx, "seconds"))))
            .executes(ctx -> runNostalgia(ctx, 120))
        );*/
        // Show help and brief documentation for TimeWarp commands and behavior
        root.then(Commands.literal("help")
            .executes(ctx -> runHelp(ctx))
        );
        dispatcher.register(root);
        extendVanillaPlacement(dispatcher);
    }

    private static void extendVanillaPlacement(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = dispatcher.findNode(List.of("place", "structure"));
        if (root == null) return;
        var argument = root.getChild("structure");
        if (argument == null) return;
        var position = argument.getChild("pos");
        if (position != null) extendPlaceArgument(argument, position, true);
        extendPlaceArgument(root, argument, false);
    }

    private static void extendPlaceArgument(CommandNode<CommandSourceStack> parent,
                                             CommandNode<CommandSourceStack> node, boolean explicitPosition) {
        var vanilla = node.getCommand();
        if (vanilla == null) return;
        // Brigadier merges a node with the same name and retains its original requirements and children.
        parent.addChild(node.createBuilder().executes(ctx -> placeSurfaceRuin(ctx, explicitPosition, vanilla)).build());
    }

    private static int placeSurfaceRuin(CommandContext<CommandSourceStack> ctx, boolean explicitPosition,
                                        Command<CommandSourceStack> vanilla)
            throws CommandSyntaxException {
        var holder = ResourceKeyArgument.getStructure(ctx, "structure");
        if (!(holder.value() instanceof SurfaceRuinStructure ruin)
                || !holder.key().location().getNamespace().equals(TimeWarp.MODID)) {
            if (vanilla != null) return vanilla.run(ctx);
            throw NOT_TIMEWARP_STRUCTURE.create();
        }
        var position = explicitPosition ? BlockPosArgument.getBlockPos(ctx, "pos")
                : BlockPos.containing(ctx.getSource().getPosition());
        return SurfaceRuinPlacement.place(ctx.getSource(), ruin, position, holder.key().location().toString());
    }

    private static int runConvert(CommandContext<CommandSourceStack> ctx, int radiusChunks) {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(net.minecraft.network.chat.Component.literal("This command must be run by a player."));
            return 0;
        }
        var server = source.getServer();

        source.sendSuccess(() -> net.minecraft.network.chat.Component.translatable("timewarp.command.ore_conversion_scheduled", radiusChunks), true);

        server.execute(() -> {
            ServerLevel level = (ServerLevel) player.level();
            ChunkPos center = new ChunkPos(player.blockPosition());

            int samples = 64;
            float chance = TimeWarpConfig.AUTO_SEED_CHANCE.get().floatValue();

            for (int dx = -radiusChunks; dx <= radiusChunks; dx++) {
                for (int dz = -radiusChunks; dz <= radiusChunks; dz++) {
                    ChunkPos cp = new ChunkPos(center.x + dx, center.z + dz);
                    WorldGenHandler.scanChunkForReplacement(level, cp, samples, chance);
                }
            }
        });

        source.sendSuccess(() -> net.minecraft.network.chat.Component.translatable("timewarp.command.ore_conversion_done"), true);
        return 1;
    }

    private static int runTestDrops(CommandContext<CommandSourceStack> ctx, int fortune, int samplesPerChunk, int radiusChunks) {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(net.minecraft.network.chat.Component.translatable("timewarp.command.must_be_player"));
            return 0;
        }
        var server = source.getServer();

        source.sendSuccess(() -> net.minecraft.network.chat.Component.translatable("timewarp.command.drop_simulation_start", fortune, samplesPerChunk, radiusChunks), true);

        server.execute(() -> {
            ServerLevel level = (ServerLevel) player.level();
            ChunkPos center = new ChunkPos(player.blockPosition());
            java.util.Random rnd = new java.util.Random();

            long totalSamples = 0;
            long matched = 0;
            long diamondCount = 0, deepslateCount = 0, ancientCount = 0, scarletOreCount = 0;
            long diamondHits = 0, deepslateHits = 0, ancientHits = 0, scarletHits = 0;

            for (int dx = -radiusChunks; dx <= radiusChunks; dx++) {
                for (int dz = -radiusChunks; dz <= radiusChunks; dz++) {
                    ChunkPos cp = new ChunkPos(center.x + dx, center.z + dz);
                    // seed per-chunk to make runs deterministic-ish
                    RandomSource rand = RandomSource.create(((long)cp.x << 32) ^ (long)cp.z);
                    int baseX = cp.getMinBlockX();
                    int baseZ = cp.getMinBlockZ();
                    int minY = Math.max(level.getMinBuildHeight(), -64);
                    int maxY = Math.min(level.getMaxBuildHeight(), 64);

                    for (int i = 0; i < samplesPerChunk; i++) {
                        totalSamples++;
                        int rx = rand.nextInt(16);
                        int rz = rand.nextInt(16);
                        int ry = rand.nextInt(Math.max(1, maxY - minY)) + minY;
                        BlockPos bpos = new BlockPos(baseX + rx, ry, baseZ + rz);
                        var state = level.getBlockState(bpos);
                        if (state.is(net.minecraft.world.level.block.Blocks.DIAMOND_ORE)) {
                            diamondCount++;
                            float chance = Math.min(1.0f, 0.12f * (1.0f + 0.5f * fortune));
                            if (rnd.nextFloat() < chance) {
                                matched++; diamondHits++;
                            }
                        } else if (state.is(net.minecraft.world.level.block.Blocks.DEEPSLATE_DIAMOND_ORE)) {
                            deepslateCount++;
                            float chance = Math.min(1.0f, 0.12f * (1.0f + 0.5f * fortune));
                            if (rnd.nextFloat() < chance) {
                                matched++; deepslateHits++;
                            }
                        } else if (state.is(net.minecraft.world.level.block.Blocks.ANCIENT_DEBRIS)) {
                            ancientCount++;
                            float chance = Math.min(1.0f, 0.12f * (1.0f + 0.5f * fortune));
                            if (rnd.nextFloat() < chance) {
                                matched++; ancientHits++;
                            }
                        } else {
                            // Scarlet ore removed — treated as non-special in drop simulation
                        }
                    }
                }
            }

            final String result = String.format("Test finished: samples=%d, matched=%d (%.2f%%). Diamond:%d hits=%d, Deepslate:%d hits=%d, Ancient:%d hits=%d, ScarletOre:%d hits=%d",
                totalSamples, matched, totalSamples == 0 ? 0.0 : (matched * 100.0 / totalSamples),
                diamondCount, diamondHits, deepslateCount, deepslateHits, ancientCount, ancientHits, scarletOreCount, scarletHits
            );
            source.sendSuccess(() -> net.minecraft.network.chat.Component.literal(result), true);
        });

        return 1;
    }

    private static int runSimulate(CommandContext<CommandSourceStack> ctx, int trials, int samplesPerChunk, int radiusChunks) {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(net.minecraft.network.chat.Component.translatable("timewarp.command.must_be_player"));
            return 0;
        }
        var server = source.getServer();

        source.sendSuccess(() -> net.minecraft.network.chat.Component.translatable("timewarp.command.simulation_start", trials, samplesPerChunk, radiusChunks), true);

        server.execute(() -> {
            ServerLevel level = (ServerLevel) player.level();
            ChunkPos center = new ChunkPos(player.blockPosition());
            java.util.Random rnd = new java.util.Random();

            long totalSamples = 0;
            long convertedHits = 0;
            for (int t = 0; t < trials; t++) {
                int dx = rnd.nextInt(2 * radiusChunks + 1) - radiusChunks;
                int dz = rnd.nextInt(2 * radiusChunks + 1) - radiusChunks;
                ChunkPos cp = new ChunkPos(center.x + dx, center.z + dz);

                int baseX = cp.getMinBlockX();
                int baseZ = cp.getMinBlockZ();
                int minY = Math.max(level.getMinBuildHeight(), -64);
                int maxY = Math.min(level.getMaxBuildHeight(), 64);
                for (int i = 0; i < samplesPerChunk; i++) {
                    totalSamples++;
                    int rx = rnd.nextInt(16);
                    int rz = rnd.nextInt(16);
                    int ry = rnd.nextInt(Math.max(1, maxY - minY)) + minY;
                    BlockPos bpos = new BlockPos(baseX + rx, ry, baseZ + rz);
                    var state = level.getBlockState(bpos);
                    if (state.is(net.minecraft.world.level.block.Blocks.DIAMOND_ORE) || state.is(net.minecraft.world.level.block.Blocks.DEEPSLATE_DIAMOND_ORE) || state.is(net.minecraft.world.level.block.Blocks.ANCIENT_DEBRIS)) {
                        if (rnd.nextFloat() < (float) TimeWarpConfig.AUTO_SEED_CHANCE.get().doubleValue()) {
                            convertedHits++;
                        }
                    }
                }
            }

            double percent = totalSamples == 0 ? 0.0 : (convertedHits * 100.0 / totalSamples);
            final String result = String.format("Simulation finished: trials=%d, samples=%d, converted=%d (%.4f%%)", trials, totalSamples, convertedHits, percent);
            source.sendSuccess(() -> net.minecraft.network.chat.Component.literal(result), true);
        });

        return 1;
    }

    // Debug: show current status for executing player
    private static int runStatus(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(net.minecraft.network.chat.Component.translatable("timewarp.command.must_be_player"));
            return 0;
        }
        var server = source.getServer();

        server.execute(() -> {
            int hist = com.timewarp.timewarp.enchantment.TimeWarpEnchantment.getHistorySize(player);
            int baseSeconds = TimeWarpConfig.REWIND_SECONDS.get();
            int desiredSeconds = baseSeconds;
            boolean hasEnchant = com.timewarp.timewarp.enchantment.TimeWarpEnchantment.hasAnyEnchant(player);
            long cooldownTicks = com.timewarp.timewarp.enchantment.TimeWarpEnchantment.getCooldownRemainingTicks(player);
            long cooldownSec = cooldownTicks / 20;
            long latestAge = com.timewarp.timewarp.enchantment.TimeWarpEnchantment.getLatestSavedAgeSeconds(player);
            long histSeconds = (long) hist * com.timewarp.timewarp.enchantment.TimeWarpEnchantment.SAMPLE_INTERVAL_SECONDS;

            source.sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                "TimeWarp status: history=" + histSeconds + "s (needs " + desiredSeconds + "s) | latestAge=" + (latestAge >= 0 ? latestAge + "s" : "n/a") + " | cooldown=" + cooldownSec + "s | XP=" + player.experienceLevel + " | hasEnchant=" + hasEnchant + " | auto_rewind_on_fatal=" + TimeWarpConfig.AUTO_REWIND_ON_FATAL.get()
            ), true);
        });

        return 1;
    }

    // Debug: force a rewind for the executing player (for testing)
    private static int runRewind(CommandContext<CommandSourceStack> ctx, int seconds) {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(net.minecraft.network.chat.Component.translatable("timewarp.command.must_be_player"));
            return 0;
        }
        var server = source.getServer();

        server.execute(() -> {
            boolean ok = com.timewarp.timewarp.enchantment.TimeWarpEnchantment.tryRewind(player, null, seconds);
            if (ok) source.sendSuccess(() -> net.minecraft.network.chat.Component.translatable("timewarp.command.forced_rewind_succeeded", seconds), true);
            else source.sendFailure(net.minecraft.network.chat.Component.translatable("timewarp.command.forced_rewind_failed"));
        });

        return 1;
    }

    private static int runNostalgia(CommandContext<CommandSourceStack> ctx, int seconds) {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(net.minecraft.network.chat.Component.translatable("timewarp.command.must_be_player"));
            return 0;
        }

        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.timewarp.timewarp.init.TimeWarpEffects.NOSTALGIA_BLIND.get(), seconds * 20, 0, false, true));
        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal("Nostalgia Blind effect applied for " + seconds + " seconds."), true);
        return 1;
    }

    // Show help about TimeWarp behavior and commands
    private static int runHelp(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(net.minecraft.network.chat.Component.translatable("timewarp.command.must_be_player"));
            return 0;
        }
        source.sendSuccess(() -> net.minecraft.network.chat.Component.translatable("timewarp.command.help"), false);
        return 1;
    }
}

