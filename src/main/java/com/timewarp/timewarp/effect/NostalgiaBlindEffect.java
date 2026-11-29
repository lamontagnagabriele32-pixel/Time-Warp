package com.timewarp.timewarp.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class NostalgiaBlindEffect extends MobEffect {
    public NostalgiaBlindEffect() {
        super(MobEffectCategory.HARMFUL, 0x553322);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        // Effect handled by client overlay and other systems.
    }
}
