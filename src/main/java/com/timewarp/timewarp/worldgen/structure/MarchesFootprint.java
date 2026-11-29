package com.timewarp.timewarp.worldgen.structure;

import com.timewarp.timewarp.worldgen.VoidMarches;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Checks both the saved biome cells and the biome seen at a block in the level. */
final class MarchesFootprint {
    private final BiomeManager manager;
    private final BiomeManager.NoiseBiomeSource source;
    private final BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();

    MarchesFootprint(Structure.GenerationContext context) {
        var cells = new Long2ObjectOpenHashMap<Holder<Biome>>();
        source = (x, y, z) -> cells.computeIfAbsent(BlockPos.asLong(x, y, z), ignored ->
                context.biomeSource().getNoiseBiome(x, y, z, context.randomState().sampler()));
        manager = new BiomeManager(source, BiomeManager.obfuscateSeed(context.seed()));
    }

    boolean contains(int x, int y, int z) {
        return source.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z)).is(VoidMarches.BIOME)
                && manager.getBiome(block.set(x, y, z)).is(VoidMarches.BIOME);
    }

    boolean containsColumn(int x, int z, int bottom, int top) {
        for (int y = bottom; y < top; y++) {
            if (!contains(x, y, z)) return false;
        }
        return contains(x, top, z);
    }
}
