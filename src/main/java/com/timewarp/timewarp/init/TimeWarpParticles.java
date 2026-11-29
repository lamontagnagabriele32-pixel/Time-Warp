package com.timewarp.timewarp.init;

import com.timewarp.timewarp.TimeWarp;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Particle types for the 3.0.0 update. The textures behind these (in
 * assets/timewarp/textures/particle/ + particles.json) are not created yet —
 * see the client-side registration in client.TimeWarpParticleFactories for
 * where the sprite lookup happens. Until art is added they render as the
 * engine's default missing-sprite placeholder rather than crashing.
 */
public class TimeWarpParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, TimeWarp.MODID);

    public static final RegistryObject<SimpleParticleType> TEMPORAL_PARTICLE =
            PARTICLE_TYPES.register("temporal_particle", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> TEMPORAL_SPARK =
            PARTICLE_TYPES.register("temporal_spark", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> TEMPORAL_FRAGMENT =
            PARTICLE_TYPES.register("temporal_fragment", () -> new SimpleParticleType(false));
}
