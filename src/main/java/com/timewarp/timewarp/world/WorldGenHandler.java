package com.timewarp.timewarp.world;

import com.timewarp.timewarp.init.TimeWarpBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.BlockEvent;
import com.timewarp.timewarp.TimeWarpConfig;
import com.timewarp.timewarp.TimeWarp;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public class WorldGenHandler {

    // Queue of newly-generated chunks to process on the server tick loop to avoid blocking chunk load
    private final Queue<PendingChunk> workQueue = new ConcurrentLinkedQueue<>();

    // Use configurable sampling and replacement chance so server owners can tune spawn frequency
    private static final int MAX_CHUNKS_PER_TICK = 2;

    private int getSamplesPerChunk() { return Math.max(16, TimeWarpConfig.AUTO_SEED_SAMPLES.get()); }
    private float getReplaceChance() { return (float) Math.max(0.0D, Math.min(1.0D, TimeWarpConfig.AUTO_SEED_CHANCE.get())); }

    private record PendingChunk(ResourceKey<Level> dimension, ChunkPos pos) {}

    @SubscribeEvent
    public void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof Level level)) return;
        if (level.isClientSide()) return;
        if (!(event.getChunk() instanceof LevelChunk chunk)) return;

        // only touch newly generated chunks
        if (chunk.getInhabitedTime() != 0) return;

        workQueue.add(new PendingChunk(level.dimension(), chunk.getPos()));
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        int processed = 0;
        PendingChunk pc;
        while (processed < MAX_CHUNKS_PER_TICK && (pc = workQueue.poll()) != null) {
            MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server == null) break;
            Level level = server.getLevel(pc.dimension());
            if (level == null) continue;

            processChunk(level, pc.pos());
            processed++;
        }
    }

    private void processChunk(Level level, ChunkPos pos) {
        // Scarlet ore generation disabled — no-op
        return;
    }

    /**
     * Scan and attempt replacement in a single chunk. Public so it can be invoked by admin command
     * on already-generated chunks.
     */
    public static void scanChunkForReplacement(Level level, ChunkPos pos, int samples, float chance) {
        // Scarlet ore replacement disabled — no-op
        return;
    }

    @SubscribeEvent
    public void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        // Scarlet ore replacement on place disabled
        return;
    }
}
