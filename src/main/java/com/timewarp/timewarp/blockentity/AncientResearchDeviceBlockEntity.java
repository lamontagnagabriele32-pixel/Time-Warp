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
 * Input Void Deepslate or Void Stone + Temporalite, get Temporalite Ore — an alternate,
 * above-ground path to the ore for players who don't want to mine for it, framed as the
 * device artificially saturating stone with temporal energy until a vein forms.
 */
public class AncientResearchDeviceBlockEntity extends AbstractSimpleMachineBlockEntity {
    // Fortune III can yield at most four Temporalite from one ore.
    public static final int TEMPORALITE_COST = 4;


    public AncientResearchDeviceBlockEntity(BlockPos pos, BlockState state) {
        super(TimeWarpBlockEntities.ANCIENT_RESEARCH_DEVICE.get(), pos, state);
    }

    @Override
    protected int materialCost() {
        return TEMPORALITE_COST;
    }

    @Override
    public String describeFailure(ItemStack input, ItemStack material) {
        if (material.is(TimeWarpItems.TEMPORALITE.get()) && material.getCount() < TEMPORALITE_COST) {
            return "gui.timewarp.ancient_research_device.need_temporalite";
        }
        return null;
    }

    @Override
    protected ItemStack computeResult(ItemStack input, ItemStack material) {
        if (input.isEmpty() || !material.is(TimeWarpItems.TEMPORALITE.get())) return ItemStack.EMPTY;
        // Host material decides which ore variant comes out -- mirrors vanilla's own
        // stone-ore / deepslate-ore split (diamond_ore vs deepslate_diamond_ore).
        if (input.is(TimeWarpBlocks.VOID_DEEPSLATE.get().asItem())) {
            return new ItemStack(TimeWarpBlocks.DEEPSLATE_TEMPORALITE_ORE.get());
        }
        if (input.is(TimeWarpBlocks.VOID_STONE.get().asItem())) {
            return new ItemStack(TimeWarpBlocks.TEMPORALITE_ORE.get());
        }
        return ItemStack.EMPTY;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInv, Player player) {
        return new SimpleMachineMenu(TimeWarpMenus.ANCIENT_RESEARCH_DEVICE.get(), windowId, playerInv, this);
    }
}
