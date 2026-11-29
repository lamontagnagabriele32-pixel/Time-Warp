package com.timewarp.timewarp.worldgen.feature;

import com.timewarp.timewarp.init.TimeWarpBlocks;
import com.timewarp.timewarp.init.VoidTerrainBlocks;
import com.timewarp.timewarp.worldgen.VoidMarches;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A cracked stump and half-buried roots, with no living foliage. */
public final class PetrifiedRemainsFeature extends Feature<NoneFeatureConfiguration> {
    public PetrifiedRemainsFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var root = context.origin();
        var substrate = level.getBlockState(root.below());
        if (!substrate.is(VoidTerrainBlocks.ASH.get()) && !substrate.is(TimeWarpBlocks.VOID_DEEPSLATE.get())) {
            return false;
        }
        var random = context.random();
        int height = 2 + random.nextInt(3);
        for (int step = 0; step < height; step++) {
            var pos = root.above(step);
            if (!level.isEmptyBlock(pos) || !level.getBiome(pos).is(VoidMarches.BIOME)) return false;
        }

        var timber = TimeWarpBlocks.VOID_STONE.get().defaultBlockState();
        for (int step = 0; step < height; step++) level.setBlock(root.above(step), timber, Block.UPDATE_CLIENTS);
        var branch = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (var direction : new Direction[] {branch, branch.getClockWise(), branch.getOpposite()}) {
            var pos = direction == branch ? root.above(height - 2).relative(direction) : root.relative(direction);
            if (!level.isEmptyBlock(pos) || !level.getBiome(pos).is(VoidMarches.BIOME)) continue;
            if (direction != branch && !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                continue;
            }
            level.setBlock(pos, timber.setValue(RotatedPillarBlock.AXIS, direction.getAxis()), Block.UPDATE_CLIENTS);
        }
        return true;
    }
}
