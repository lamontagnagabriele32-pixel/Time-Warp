package com.timewarp.timewarp.worldgen.structure;

import java.util.Arrays;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.Beardifier;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Samples all columns using one vanilla noise interpolator for the whole footprint. */
final class RuinSurfaceSurvey {
    static final int UNSUITABLE = Integer.MIN_VALUE;
    private static final int UNSAMPLED = Integer.MAX_VALUE;

    private final BoundingBox footprint;
    private final int width;
    private final int[] heights;

    private RuinSurfaceSurvey(BoundingBox footprint) {
        this.footprint = footprint;
        width = footprint.maxX() - footprint.minX() + 1;
        heights = new int[width * (footprint.maxZ() - footprint.minZ() + 1)];
        Arrays.fill(heights, UNSAMPLED);
    }

    static RuinSurfaceSurvey measure(Structure.GenerationContext context, BoundingBox footprint) {
        var survey = new RuinSurfaceSurvey(footprint);
        if (context.chunkGenerator() instanceof NoiseBasedChunkGenerator noiseGenerator) {
            survey.measureNoise(context, noiseGenerator.generatorSettings().value());
        } else {
            for (int z = footprint.minZ(); z <= footprint.maxZ(); z++) {
                for (int x = footprint.minX(); x <= footprint.maxX(); x++) {
                    int surface = context.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                            context.heightAccessor(), context.randomState());
                    int solid = context.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                            context.heightAccessor(), context.randomState());
                    survey.heights[survey.index(x, z)] = surface == solid ? solid : UNSUITABLE;
                }
            }
        }
        return survey;
    }

    int height(int x, int z) {
        int height = heights[index(x, z)];
        return height == UNSAMPLED ? UNSUITABLE : height;
    }

    private int index(int x, int z) {
        return (z - footprint.minZ()) * width + x - footprint.minX();
    }

    private void measureNoise(Structure.GenerationContext context, NoiseGeneratorSettings generatorSettings) {
        var settings = generatorSettings.noiseSettings().clampToHeightAccessor(context.heightAccessor());
        int cellWidth = settings.getCellWidth();
        int cellHeight = settings.getCellHeight();
        for (int x = Math.floorDiv(footprint.minX(), 16) * 16; x <= footprint.maxX(); x += 16) {
            for (int z = Math.floorDiv(footprint.minZ(), 16) * 16; z <= footprint.maxZ(); z += 16) {
                measureChunk(context, generatorSettings, settings, x, z, cellWidth, cellHeight);
            }
        }
    }

    private void measureChunk(Structure.GenerationContext context, NoiseGeneratorSettings generatorSettings,
                              NoiseSettings settings, int minX, int minZ, int cellWidth, int cellHeight) {
        // The vanilla aquifer's cache is scoped to one actual chunk.
        int horizontalCells = 16 / cellWidth;
        int yCells = settings.height() / cellHeight;
        var noise = new Columns(horizontalCells, context, minX, minZ, settings, generatorSettings);

        noise.initializeForFirstCellX();
        try {
            for (int cx = 0; cx < horizontalCells; cx++) {
                noise.advanceCellX(cx);
                int cellX = minX + cx * cellWidth;
                int x1 = Math.max(footprint.minX(), cellX);
                int x2 = Math.min(footprint.maxX(), cellX + cellWidth - 1);
                for (int cz = 0; cz < horizontalCells; cz++) {
                    int cellZ = minZ + cz * cellWidth;
                    int z1 = Math.max(footprint.minZ(), cellZ);
                    int z2 = Math.min(footprint.maxZ(), cellZ + cellWidth - 1);
                    if (x1 > x2 || z1 > z2) continue;
                    int unresolved = (x2 - x1 + 1) * (z2 - z1 + 1);
                    for (int cy = yCells - 1; cy >= 0 && unresolved > 0; cy--) {
                        noise.selectCellYZ(cy, cz);
                        int cellY = settings.minY() + cy * cellHeight;
                        for (int dy = cellHeight - 1; dy >= 0 && unresolved > 0; dy--) {
                            int y = cellY + dy;
                            noise.updateForY(y, (double) dy / cellHeight);
                            for (int x = x1; x <= x2; x++) {
                                noise.updateForX(x, (double) (x - cellX) / cellWidth);
                                for (int z = z1; z <= z2; z++) {
                                    int index = index(x, z);
                                    if (heights[index] != UNSAMPLED) continue;
                                    noise.updateForZ(z, (double) (z - cellZ) / cellWidth);
                                    var state = noise.sample();
                                    if (state == null) state = generatorSettings.defaultBlock();
                                    if (state.isAir()) continue;
                                    heights[index] = state.getFluidState().isEmpty() && state.blocksMotion()
                                            ? y + 1 : UNSUITABLE;
                                    unresolved--;
                                }
                            }
                        }
                    }
                }
                noise.swapSlices();
            }
        } finally {
            noise.stopInterpolation();
        }
    }

    private static final class Columns extends NoiseChunk {
        private Columns(int cells, Structure.GenerationContext context, int x, int z, NoiseSettings settings,
                        NoiseGeneratorSettings generatorSettings) {
            super(cells, context.randomState(), x, z, settings,
                    new Beardifier(ObjectLists.<Beardifier.Rigid>emptyList().listIterator(),
                            ObjectLists.<JigsawJunction>emptyList().listIterator()),
                    generatorSettings, fluids(generatorSettings), Blender.empty());
        }

        private static Aquifer.FluidPicker fluids(NoiseGeneratorSettings settings) {
            var lava = new Aquifer.FluidStatus(-54, Blocks.LAVA.defaultBlockState());
            var ocean = new Aquifer.FluidStatus(settings.seaLevel(), settings.defaultFluid());
            return (x, y, z) -> y < Math.min(-54, settings.seaLevel()) ? lava : ocean;
        }

        private net.minecraft.world.level.block.state.BlockState sample() {
            return super.getInterpolatedState();
        }
    }
}
