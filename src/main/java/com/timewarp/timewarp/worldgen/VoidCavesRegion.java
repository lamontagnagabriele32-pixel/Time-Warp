package com.timewarp.timewarp.worldgen;

import com.mojang.datafixers.util.Pair;
import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.world.VoidBiome;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import terrablender.api.ModifiedVanillaOverworldBuilder;
import terrablender.api.Region;
import terrablender.api.RegionType;
import terrablender.api.Regions;

/** Optional integration loaded only when TerraBlender is installed. */
public final class VoidCavesRegion extends Region {
    private static final Climate.Parameter VOID_HUMIDITY = Climate.Parameter.span(-0.35F, 0.35F);

    private VoidCavesRegion() {
        super(ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "void_caves_region"), RegionType.OVERWORLD, 1);
    }

    public static void register() {
        Regions.register(new VoidCavesRegion());
    }

    @Override
    public void addBiomes(Registry<Biome> registry, Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        // Dry and humid fringes of the same Deep Dark pocket keep their vanilla biome.
        for (var mapping : new ModifiedVanillaOverworldBuilder().build()) {
            var point = mapping.getFirst();
            var humidity = point.humidity();
            long min = Math.max(humidity.min(), VOID_HUMIDITY.min());
            long max = Math.min(humidity.max(), VOID_HUMIDITY.max());
            if (!mapping.getSecond().equals(Biomes.DEEP_DARK) || min > max) {
                mapper.accept(mapping);
                continue;
            }
            if (humidity.min() < min) addBiome(mapper, withHumidity(point, humidity.min(), min - 1), Biomes.DEEP_DARK);
            addBiome(mapper, withHumidity(point, min, max), VoidBiome.VOID_CAVES);
            if (humidity.max() > max) addBiome(mapper, withHumidity(point, max + 1, humidity.max()), Biomes.DEEP_DARK);
        }
    }

    private static Climate.ParameterPoint withHumidity(Climate.ParameterPoint point, long min, long max) {
        return new Climate.ParameterPoint(point.temperature(), new Climate.Parameter(min, max),
                point.continentalness(), point.erosion(), point.depth(), point.weirdness(), point.offset());
    }
}
