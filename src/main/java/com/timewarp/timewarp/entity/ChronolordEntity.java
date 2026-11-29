package com.timewarp.timewarp.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Chronolord entity stub: boss removed — keep minimal class to avoid compilation issues
 * (no attribute registration, no bossbar, no drops).
 */
public class ChronolordEntity extends Monster {

    public ChronolordEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

}
