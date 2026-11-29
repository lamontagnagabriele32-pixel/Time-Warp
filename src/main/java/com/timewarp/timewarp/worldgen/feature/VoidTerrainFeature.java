package com.timewarp.timewarp.worldgen.feature;

import com.timewarp.timewarp.init.TimeWarpBlocks;
import com.timewarp.timewarp.init.VoidTerrainBlocks;
import com.timewarp.timewarp.world.VoidBiome;
import com.timewarp.timewarp.worldgen.VoidMarches;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Colours the existing geology after caves and ores have generated. Only writes in the current chunk. */
public final class VoidTerrainFeature extends Feature<NoneFeatureConfiguration> {
    public VoidTerrainFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var pos = new ChunkPos(context.origin());
        var chunk = level.getChunk(pos.x, pos.z);
        var cursor = new BlockPos.MutableBlockPos();
        boolean changed = false;
        for (int index = 0; index < chunk.getSectionsCount(); index++) {
            var section = chunk.getSection(index);
            if (section.hasOnlyAir() || !section.getBiomes().maybeHas(VoidTerrainFeature::isVoid)) continue;
            int minY = chunk.getSectionYFromSectionIndex(index) << 4;
            for (int qy = 0; qy < 4; qy++) {
                for (int qz = 0; qz < 4; qz++) {
                    for (int qx = 0; qx < 4; qx++) {
                        if (!isVoid(section.getNoiseBiome(qx, qy, qz))) continue;
                        for (int dy = 0; dy < 4; dy++) {
                            for (int dz = 0; dz < 4; dz++) {
                                for (int dx = 0; dx < 4; dx++) {
                                    int x = qx * 4 + dx;
                                    int y = qy * 4 + dy;
                                    int z = qz * 4 + dz;
                                    var original = section.getBlockState(x, y, z);
                                    var replacement = Geology.STATES.get(original.getBlock());
                                    if (replacement == null && !original.isAir()
                                            && (original.is(BlockTags.LEAVES) || original.is(BlockTags.FLOWERS))) {
                                        replacement = Blocks.AIR.defaultBlockState();
                                    }
                                    if (replacement == null) continue;
                                    changed |= level.setBlock(cursor.set(pos.getMinBlockX() + x, minY + y,
                                            pos.getMinBlockZ() + z), replacement, Block.UPDATE_CLIENTS);
                                }
                            }
                        }
                    }
                }
            }
        }
        return changed;
    }

    private static boolean isVoid(Holder<Biome> biome) {
        return biome.is(VoidMarches.BIOME) || biome.is(VoidBiome.VOID_CAVES);
    }

    private static final class Geology {
        private static final Map<Block, BlockState> STATES = create();

        private static Map<Block, BlockState> create() {
            var states = new HashMap<Block, BlockState>();
            replace(states, TimeWarpBlocks.VOID_STONE.get(), Blocks.STONE);
            replace(states, TimeWarpBlocks.VOID_DEEPSLATE.get(), Blocks.DEEPSLATE);
            replace(states, VoidTerrainBlocks.SHALE.get(), Blocks.ANDESITE, Blocks.DIORITE, Blocks.GRANITE,
                    Blocks.TUFF, Blocks.CALCITE, Blocks.DRIPSTONE_BLOCK, Blocks.BASALT, Blocks.SMOOTH_BASALT);
            replace(states, VoidTerrainBlocks.ASH.get(), Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT,
                    Blocks.PODZOL, Blocks.ROOTED_DIRT, Blocks.MYCELIUM, Blocks.MUD, Blocks.SNOW_BLOCK);
            replace(states, VoidTerrainBlocks.SEDIMENT.get(), Blocks.GRAVEL, Blocks.SAND, Blocks.RED_SAND,
                    Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.CLAY);
            for (var mineral : VoidTerrainBlocks.Mineral.values()) {
                replace(states, VoidTerrainBlocks.ore(mineral), mineral.stone, mineral.deepslate);
            }
            return Map.copyOf(states);
        }

        private static void replace(Map<Block, BlockState> states, Block variant, Block... sources) {
            for (var source : sources) states.put(source, variant.defaultBlockState());
        }
    }
}
