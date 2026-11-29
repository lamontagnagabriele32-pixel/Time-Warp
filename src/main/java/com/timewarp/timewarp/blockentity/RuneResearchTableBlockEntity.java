package com.timewarp.timewarp.blockentity;

import com.timewarp.timewarp.init.TimeWarpBlockEntities;
import com.timewarp.timewarp.init.TimeWarpBlocks;
import com.timewarp.timewarp.init.TimeWarpItems;
import com.timewarp.timewarp.init.TimeWarpMenus;
import com.timewarp.timewarp.menu.SimpleMachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Input a plain Void Deepslate piece + a Temporal Rune, get back its runed counterpart
 * (rune_deepslate, ancient_rune_pillar). This is the promised follow-up to the earlier
 * decision to ship those blocks without rune engravings — the engraving is now something
 * you actively do here, rather than a texture baked in from the start.
 */
public class RuneResearchTableBlockEntity extends AbstractSimpleMachineBlockEntity {

    public RuneResearchTableBlockEntity(BlockPos pos, BlockState state) {
        super(TimeWarpBlockEntities.RUNE_RESEARCH_TABLE.get(), pos, state);
    }

    @Override
    protected ItemStack computeResult(ItemStack input, ItemStack material) {
        if (input.isEmpty() || !material.is(TimeWarpItems.TEMPORAL_RUNE.get())) {
            return ItemStack.EMPTY;
        }
        if (input.is(TimeWarpBlocks.VOID_DEEPSLATE.get().asItem())) {
            return new ItemStack(TimeWarpBlocks.RUNE_DEEPSLATE.get());
        }
        if (input.is(TimeWarpBlocks.ANCIENT_VOID_PILLAR.get().asItem())) {
            return new ItemStack(TimeWarpBlocks.ANCIENT_RUNE_PILLAR.get());
        }
        return ItemStack.EMPTY;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInv, Player player) {
        return new SimpleMachineMenu(TimeWarpMenus.RUNE_RESEARCH_TABLE.get(), windowId, playerInv, this);
    }
}
