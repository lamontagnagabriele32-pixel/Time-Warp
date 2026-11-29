package com.timewarp.timewarp.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Three temporal sprites with distinct sizes, movement and lifetimes. */
@OnlyIn(Dist.CLIENT)
public class TemporalGenericParticle extends TextureSheetParticle {

    public enum Kind { PARTICLE, SPARK, FRAGMENT }

    protected TemporalGenericParticle(ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz, Kind kind, SpriteSet sprites) {
        super(level, x, y, z, dx, dy, dz);
        this.setSpriteFromAge(sprites);
        this.hasPhysics = kind == Kind.FRAGMENT;
        this.gravity = kind == Kind.SPARK ? 0.02f : 0.0f;

        switch (kind) {
            case SPARK -> {
                this.quadSize = 0.08f + this.random.nextFloat() * 0.05f;
                this.lifetime = 10 + this.random.nextInt(6);
            }
            case FRAGMENT -> {
                this.quadSize = 0.15f + this.random.nextFloat() * 0.1f;
                this.lifetime = 30 + this.random.nextInt(20);
            }
            default -> {
                this.quadSize = 0.1f + this.random.nextFloat() * 0.06f;
                this.lifetime = 20 + this.random.nextInt(10);
            }
        }

        // Cyan temporal-energy accent, per the 3.0.0 palette.
        this.rCol = 0.66f;
        this.gCol = 0.85f;
        this.bCol = 0.80f;
        this.xd = dx;
        this.yd = dy;
        this.zd = dz;
    }

    @Override
    public void tick() {
        super.tick();
        alpha = 0.8f * (1.0f - (float) age / lifetime);
    }

    @Override
    public float getQuadSize(float partialTicks) {
        float lifeRatio = ((float) this.age + partialTicks) / (float) this.lifetime;
        return this.quadSize * (1.0f - lifeRatio * 0.5f);
    }

    @Override
    public int getLightColor(float partialTick) {
        // Fully self-lit: temporal energy doesn't rely on ambient block light.
        return 15728880;
    }

    @Override
    public net.minecraft.client.particle.ParticleRenderType getRenderType() {
        return net.minecraft.client.particle.ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @OnlyIn(Dist.CLIENT)
    public static class ParticleProviderImpl implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final Kind kind;

        public ParticleProviderImpl(SpriteSet sprites, Kind kind) {
            this.sprites = sprites;
            this.kind = kind;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                        double dx, double dy, double dz) {
            return new TemporalGenericParticle(level, x, y, z, dx, dy, dz, kind, sprites);
        }
    }
}
