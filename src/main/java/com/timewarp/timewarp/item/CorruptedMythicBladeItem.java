package com.timewarp.timewarp.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.Item.Properties;

public class CorruptedMythicBladeItem extends SwordItem {
    public CorruptedMythicBladeItem() {
        super(Tiers.NETHERITE, 9, -2.2F, 
            new Properties()
                .fireResistant()
                .rarity(Rarity.EPIC)
        );
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        Level level = attacker.level();
        if (!level.isClientSide()) {
            for (int i = 0; i < 30; i++) {
                level.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                    target.getX() + (level.random.nextDouble() - 0.5) * 2,
                    target.getY() + level.random.nextDouble() * 2,
                    target.getZ() + (level.random.nextDouble() - 0.5) * 2,
                    0, 0.1, 0);
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }
}
