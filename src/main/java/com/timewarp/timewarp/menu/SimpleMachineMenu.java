package com.timewarp.timewarp.menu;

import com.timewarp.timewarp.blockentity.AbstractSimpleMachineBlockEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

/**
 * Shared menu for the "legacy smithing" style machines: Input + Material -> Output
 * preview. The output slot is take-only and consumes one Input and one Material the
 * moment the player actually removes it — mirroring how the pre-1.20 Smithing Table
 * behaved, which is the exact reference screenshot this whole family is modeled on.
 */
public class SimpleMachineMenu extends AbstractContainerMenu {

    private static final int PLAYER_INV_START = 3;
    private static final int PLAYER_INV_END = PLAYER_INV_START + 36;

    private final AbstractSimpleMachineBlockEntity blockEntity;

    public SimpleMachineMenu(MenuType<?> type, int windowId, Inventory playerInv, AbstractSimpleMachineBlockEntity blockEntity) {
        super(type, windowId);
        this.blockEntity = blockEntity;

        var inventory = blockEntity.getInventory();
        // Slot positions line up with the slot frames baked into each machine texture.
        addSlot(new SlotItemHandler(inventory, AbstractSimpleMachineBlockEntity.SLOT_INPUT, 22, 48));
        addSlot(new SlotItemHandler(inventory, AbstractSimpleMachineBlockEntity.SLOT_MATERIAL, 70, 48));
        addSlot(new SlotItemHandler(inventory, AbstractSimpleMachineBlockEntity.SLOT_OUTPUT, 134, 48) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(net.minecraft.world.entity.player.Player player, ItemStack stack) {
                finishCraft(player);
                super.onTake(player, stack);
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 142));
        }
    }

    public AbstractSimpleMachineBlockEntity getBlockEntity() {
        return blockEntity;
    }

    @Override
    public boolean stillValid(Player player) {
        var level = blockEntity.getLevel();
        if (level == null || !level.hasChunkAt(blockEntity.getBlockPos())
                || level.getBlockEntity(blockEntity.getBlockPos()) != blockEntity) return false;
        return player.distanceToSqr(blockEntity.getBlockPos().getX() + 0.5, blockEntity.getBlockPos().getY() + 0.5,
                blockEntity.getBlockPos().getZ() + 0.5) <= 64.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot sourceSlot = slots.get(index);
        if (!sourceSlot.hasItem()) return ItemStack.EMPTY;

        ItemStack sourceStack = sourceSlot.getItem();
        ItemStack copy = sourceStack.copy();

        if (index < PLAYER_INV_START) {
            // Move a copy first, then consume: consuming recomputes (and replaces) the
            // output slot, which used to wipe or duplicate the stack being moved.
            ItemStack moving = sourceStack.copy();
            if (!moveItemStackTo(moving, PLAYER_INV_START, PLAYER_INV_END, true)) {
                return ItemStack.EMPTY;
            }
            if (index == AbstractSimpleMachineBlockEntity.SLOT_OUTPUT) {
                if (!moving.isEmpty()) return ItemStack.EMPTY; // didn't fit completely: take nothing
                finishCraft(player);
                return copy;
            }
            sourceStack.setCount(moving.getCount());
        } else {
            if (!moveItemStackTo(sourceStack, AbstractSimpleMachineBlockEntity.SLOT_INPUT, AbstractSimpleMachineBlockEntity.SLOT_MATERIAL + 1, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (sourceStack.isEmpty()) {
            sourceSlot.set(ItemStack.EMPTY);
        } else {
            sourceSlot.setChanged();
        }
        blockEntity.refreshOutput();
        return copy;
    }

    private void finishCraft(Player player) {
        blockEntity.consumeIngredients();
        var action = blockEntity instanceof com.timewarp.timewarp.blockentity.RuneAltarBlockEntity
                ? com.timewarp.timewarp.network.PlayerActionAnimation.Action.RUNE
                : com.timewarp.timewarp.network.PlayerActionAnimation.Action.MACHINE;
        com.timewarp.timewarp.network.PlayerActionAnimation.play(player, action);
    }
}
