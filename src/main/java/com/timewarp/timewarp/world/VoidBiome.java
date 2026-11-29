package com.timewarp.timewarp.world;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.registries.Registries;

public class VoidBiome {
    public static final ResourceKey<Biome> VOID_CAVES = ResourceKey.create(Registries.BIOME,
        ResourceLocation.fromNamespaceAndPath("timewarp", "void_caves"));
    
    // Biome registration will be done via JSON datapack in resources/data/timewarp/worldgen/biome/
    // This is the preferred method for Minecraft 1.20.1
}
