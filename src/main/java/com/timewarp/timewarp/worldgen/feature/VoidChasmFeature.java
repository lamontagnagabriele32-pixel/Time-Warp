package com.timewarp.timewarp.worldgen.feature;

import com.mojang.serialization.Codec;
import com.timewarp.timewarp.init.TimeWarpBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The surface entrance into Void Caves: a ragged vertical shaft dropping from the
 * surface down toward cave depth, its lower third lined with Void Deepslate instead of
 * plain stone -- a visible "something broke through from below" scar, not a clean
 * cylinder. This is what gives the village structures a reason to exist where they do
 * (sez narrative: a settlement that the ground opened up underneath), and is a
 * deliberately simple custom {@link Feature} rather than a JSON-configured one because
 * vanilla has no built-in "irregular vertical shaft" feature type to configure.
 * <p>
 * Placement (rarity, which surface biomes it can roll in) is entirely handled by the
 * placed feature + biome modifier that reference this, not by anything in here --
 * this class only knows how to carve and line one shaft once asked to.
 */
public class VoidChasmFeature extends Feature<NoneFeatureConfiguration> {

    private static final int MIN_DEPTH = 28;
    private static final int MAX_DEPTH = 48;
    private static final int BASE_RADIUS = 3;

    public VoidChasmFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        // Start at the real surface at this column, not wherever the placement
        // modifiers happened to sample -- avoids carving into the middle of a hill.
        BlockPos.MutableBlockPos surface = origin.mutable()
                .setY(level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, origin.getX(), origin.getZ()));

        int depth = MIN_DEPTH + random.nextInt(MAX_DEPTH - MIN_DEPTH + 1);
        int bottomY = surface.getY() - depth;
        int liningStartY = surface.getY() - (depth * 2 / 3); // bottom third gets Void Deepslate walls

        boolean carvedAnything = false;

        for (int y = surface.getY(); y >= bottomY; y--) {
            // Radius jitters per-layer instead of staying a perfect cylinder -- a
            // sinkhole should look torn open, not drilled.
            double depthProgress = (surface.getY() - y) / (double) depth;
            int radius = Math.max(1, BASE_RADIUS - (int) Math.round(depthProgress * 1.5)
                    + random.nextInt(3) - 1);

            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz > radius * radius) continue; // keep it roughly round, not square

                    BlockPos pos = new BlockPos(origin.getX() + dx, y, origin.getZ() + dz);
                    BlockState current = level.getBlockState(pos);
                    if (current.isAir() || current.liquid()) continue;

                    boolean nearEdge = dx * dx + dz * dz >= (radius - 1) * (radius - 1);
                    if (y <= liningStartY && nearEdge) {
                        // Line the lower third's walls with Void Deepslate instead of
                        // just hollowing it out -- this is what makes it read as
                        // "connected to the Void" rather than an ordinary sinkhole.
                        level.setBlock(pos, TimeWarpBlocks.VOID_DEEPSLATE.get().defaultBlockState(), 2);
                    } else {
                        level.setBlock(pos, Blocks.CAVE_AIR.defaultBlockState(), 2);
                    }
                    carvedAnything = true;
                }
            }
        }

        return carvedAnything;
    }
}
