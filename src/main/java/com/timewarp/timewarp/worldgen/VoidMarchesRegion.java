package com.timewarp.timewarp.worldgen;

import com.mojang.datafixers.util.Pair;
import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.init.TimeWarpBlocks;
import com.timewarp.timewarp.init.VoidTerrainBlocks;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import terrablender.api.Region;
import terrablender.api.RegionType;
import terrablender.api.Regions;
import terrablender.api.SurfaceRuleManager;

public final class VoidMarchesRegion extends Region {
    private VoidMarchesRegion() {
        super(ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "void_marches_region"), RegionType.OVERWORLD, 2);
    }

    public static void register() {
        Regions.register(new VoidMarchesRegion());
        var weatheredSoil = SurfaceRules.state(VoidTerrainBlocks.ASH.get().defaultBlockState());
        var sediment = SurfaceRules.state(VoidTerrainBlocks.SEDIMENT.get().defaultBlockState());
        var oxidizedStone = SurfaceRules.state(TimeWarpBlocks.VOID_DEEPSLATE.get().defaultBlockState());
        SurfaceRuleManager.addSurfaceRules(SurfaceRuleManager.RuleCategory.OVERWORLD, TimeWarp.MODID,
                SurfaceRules.ifTrue(SurfaceRules.isBiome(VoidMarches.BIOME),
                        SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(), SurfaceRules.sequence(
                                SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR,
                                        SurfaceRules.sequence(
                                                SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(-1, 0), SurfaceRules.sequence(
                                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.08), oxidizedStone),
                                                        weatheredSoil)),
                                                sediment)),
                                SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, weatheredSoil)))));
    }

    @Override
    public void addBiomes(Registry<Biome> registry, Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        addModifiedVanillaOverworldBiomes(mapper, builder -> {
            builder.replaceBiome(Biomes.PLAINS, VoidMarches.BIOME);
            builder.replaceBiome(Biomes.FOREST, VoidMarches.BIOME);
            builder.replaceBiome(Biomes.SUNFLOWER_PLAINS, VoidMarches.BIOME);
        });
    }
}
