package com.timewarp.timewarp.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ScarletIngotItem extends Item {
    public ScarletIngotItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getEntityLifespan(ItemStack itemStack, Level level) {
        return -1; // Never despawn
    }
}
