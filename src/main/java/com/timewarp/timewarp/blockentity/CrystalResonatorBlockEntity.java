package com.timewarp.timewarp.blockentity;

import com.timewarp.timewarp.init.TimeWarpBlockEntities;
import com.timewarp.timewarp.init.TimeWarpItems;
import com.timewarp.timewarp.init.TimeWarpMenus;
import com.timewarp.timewarp.item.MemoryCrystalItem;
import com.timewarp.timewarp.menu.SimpleMachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Input any Memory Crystal + Temporalite, get a Temporal Rune back — the crystal isn't
 * consumed into nothing, it's "resonated" to release usable rune energy. The crystal
 * itself is spent in the process (this is the sink for Memory Crystals once you've
 * listened to them, not a duplication trick).
 */
public class CrystalResonatorBlockEntity extends AbstractSimpleMachineBlockEntity {

    public CrystalResonatorBlockEntity(BlockPos pos, BlockState state) {
        super(TimeWarpBlockEntities.CRYSTAL_RESONATOR.get(), pos, state);
    }

    @Override
    protected ItemStack computeResult(ItemStack input, ItemStack material) {
        if (input.isEmpty() || !(input.getItem() instanceof MemoryCrystalItem)) return ItemStack.EMPTY;
        if (!material.is(TimeWarpItems.TEMPORALITE.get())) return ItemStack.EMPTY;
        return new ItemStack(TimeWarpItems.TEMPORAL_RUNE.get(), 1);
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInv, Player player) {
        return new SimpleMachineMenu(TimeWarpMenus.CRYSTAL_RESONATOR.get(), windowId, playerInv, this);
    }
}
