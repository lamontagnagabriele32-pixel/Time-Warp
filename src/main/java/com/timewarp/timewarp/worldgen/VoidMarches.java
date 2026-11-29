package com.timewarp.timewarp.worldgen;

import com.timewarp.timewarp.TimeWarp;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

public final class VoidMarches {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "void_marches"));

    private VoidMarches() {}
}
