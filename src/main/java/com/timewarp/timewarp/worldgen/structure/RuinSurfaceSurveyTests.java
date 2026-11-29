package com.timewarp.timewarp.worldgen.structure;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("timewarp")
@PrefixGameTestTemplate(false)
public final class RuinSurfaceSurveyTests {
    @GameTest(template = "tests/workshop")
    public static void batchedSurveyMatchesTheNormalOverworldHeightmaps(GameTestHelper test) {
        var level = test.getLevel();
        var registries = level.registryAccess();
        var preset = registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL);
        var generator = (NoiseBasedChunkGenerator) preset.value().createWorldDimensions().overworld();
        long seed = 20261128L;
        var noise = RandomState.create(generator.generatorSettings().value(),
                registries.registryOrThrow(Registries.NOISE).asLookup(), seed);
        var context = new Structure.GenerationContext(registries, generator, generator.getBiomeSource(), noise,
                level.getStructureManager(), seed, new ChunkPos(-1, 0), level, biome -> true);
        var box = new BoundingBox(-21, 0, -3, 19, 0, 19);
        var surveyed = RuinSurfaceSurvey.measure(context, box);
        for (int x = box.minX(); x <= box.maxX(); x += 5) {
            for (int z = box.minZ(); z <= box.maxZ(); z += 4) {
                int top = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, noise);
                int solid = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, noise);
                int expected = top == solid ? solid : RuinSurfaceSurvey.UNSUITABLE;
                test.assertTrue(surveyed.height(x, z) == expected, "Heightmap mismatch at " + x + ", " + z
                        + " expected " + expected + ", got " + surveyed.height(x, z));
            }
        }
        test.succeed();
    }
}

