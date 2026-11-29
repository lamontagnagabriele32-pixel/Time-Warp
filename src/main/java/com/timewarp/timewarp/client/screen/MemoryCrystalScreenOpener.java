package com.timewarp.timewarp.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class MemoryCrystalScreenOpener {
    public static void open(int recordingId, ItemStack stack) {
        Minecraft.getInstance().setScreen(new MemoryCrystalScreen(recordingId, stack));
    }
}
