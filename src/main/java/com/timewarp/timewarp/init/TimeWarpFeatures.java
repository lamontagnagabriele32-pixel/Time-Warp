package com.timewarp.timewarp.init;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.worldgen.feature.VoidChasmFeature;
import com.timewarp.timewarp.worldgen.feature.PetrifiedRemainsFeature;
import com.timewarp.timewarp.worldgen.feature.VoidTerrainFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class TimeWarpFeatures {

    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(ForgeRegistries.FEATURES, TimeWarp.MODID);

    public static final RegistryObject<VoidChasmFeature> VOID_CHASM =
            FEATURES.register("void_chasm", () -> new VoidChasmFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistryObject<VoidTerrainFeature> VOID_TERRAIN =
            FEATURES.register("void_terrain", VoidTerrainFeature::new);

    public static final RegistryObject<PetrifiedRemainsFeature> PETRIFIED_REMAINS =
            FEATURES.register("petrified_remains", PetrifiedRemainsFeature::new);
}
