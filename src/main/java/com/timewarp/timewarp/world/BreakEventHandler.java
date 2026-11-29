package com.timewarp.timewarp.world;

import com.timewarp.timewarp.init.TimeWarpBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;

public class BreakEventHandler {

    @SubscribeEvent
    public static void onBlockBreak(BreakEvent event) {
        Level level = (Level) event.getLevel();
        if (level.isClientSide()) return;

        var state = event.getState();


        if (!(state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.ANCIENT_DEBRIS))) return;

        Player player = event.getPlayer();
        int fortune = player == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, player.getMainHandItem());

        final float baseChance = 0.12f; // match AddScarletShardModifier (updated)
        float chance = baseChance * (1.0f + 0.5f * fortune);

        if (chance >= 1.0f) {
            // guaranteed drop — spawn fire particles around the broken block
            if (level instanceof ServerLevel sl) {
                BlockPos pos = event.getPos();
                sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 40, 0.6, 0.8, 0.6, 0.05);
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 16, 0.4, 0.6, 0.4, 0.02);
            }
        }
    }
}
