package com.timewarp.timewarp.menu;

import com.timewarp.timewarp.blockentity.ForgeAnimationState;
import com.timewarp.timewarp.blockentity.TemporalForgeBlockEntity;
import com.timewarp.timewarp.init.TimeWarpMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.SimpleContainerData;
import com.timewarp.timewarp.init.TimeWarpBlocks;
import net.minecraftforge.items.SlotItemHandler;

public class TemporalForgeMenu extends AbstractContainerMenu {

    // Menu-slot indices (not block-entity indices: the Forge's unused slot 0 is hidden).
    private static final int MENU_ARMOR = 0, MENU_TEMPORALITE = 1, MENU_RUNE = 2;
    private static final int PLAYER_INV_START = 4;
    private static final int PLAYER_INV_END = PLAYER_INV_START + 36; // 27 storage + 9 hotbar

    private final TemporalForgeBlockEntity blockEntity;
    private final ContainerData data;

    public TemporalForgeMenu(int windowId, Inventory playerInv, TemporalForgeBlockEntity blockEntity, ContainerData data) {
        super(TimeWarpMenus.TEMPORAL_FORGE.get(), windowId);
        this.blockEntity = blockEntity;
        this.data = data;

        var inventory = blockEntity.getInventory();
        // Four visible slots (Armor, Temporalite, Rune Core, Output). The block entity's
        // generic slot 0 was never read by any recipe logic, so it is no longer exposed:
        // items dropped into it simply vanished from the player's point of view.
        addSlot(inputSlot(inventory, TemporalForgeBlockEntity.SLOT_ARMOR, 24));
        addSlot(inputSlot(inventory, TemporalForgeBlockEntity.SLOT_TEMPORALITE, 52));
        addSlot(inputSlot(inventory, TemporalForgeBlockEntity.SLOT_RUNE, 80));
        addSlot(new SlotItemHandler(inventory, TemporalForgeBlockEntity.SLOT_OUTPUT, 136, 29) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false; // output-only
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 120 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 178));
        }

        addDataSlots(data);
    }

    private Slot inputSlot(net.minecraftforge.items.IItemHandler inventory, int index, int x) {
        return new SlotItemHandler(inventory, index, x, 29) {
            @Override
            public boolean mayPickup(Player player) {
                return !isProcessing() && super.mayPickup(player);
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return !isProcessing() && super.mayPlace(stack);
            }
        };
    }

    public static TemporalForgeMenu fromNetwork(int windowId, Inventory playerInv, FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        var forge = new TemporalForgeBlockEntity(pos, TimeWarpBlocks.TEMPORAL_FORGE.get().defaultBlockState());
        return new TemporalForgeMenu(windowId, playerInv, forge, new SimpleContainerData(7));
    }

    public boolean canStart() {
        return data.get(6) != 0;
    }

    public ForgeAnimationState getAnimationState() {
        return ForgeAnimationState.byId(data.get(2));
    }

    public float craftProgress() {
        if (!isProcessing()) return 0;
        int elapsed = getStateTicks();
        int total = 0;
        var current = getAnimationState();
        for (var stage : ForgeAnimationState.values()) {
            int duration = stage.getDurationTicks();
            if (stage.ordinal() < current.ordinal()) elapsed += duration;
            total += duration;
        }
        return total == 0 ? 0 : (float) elapsed / total;
    }

    public int getStateTicks() {
        return data.get(3);
    }

    public int getStateDuration() {
        return data.get(4);
    }

    public boolean isProcessing() {
        return data.get(5) != 0;
    }

    public int getEnergy() {
        return data.get(0);
    }

    public int getMaxEnergy() {
        return data.get(1);
    }

    public TemporalForgeBlockEntity getBlockEntity() {
        return blockEntity;
    }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot sourceSlot = slots.get(index);
        if (!sourceSlot.hasItem() || !sourceSlot.mayPickup(player)) return ItemStack.EMPTY;
        if (isProcessing() && index >= PLAYER_INV_START) return ItemStack.EMPTY;

        ItemStack sourceStack = sourceSlot.getItem();
        ItemStack copy = sourceStack.copy();

        if (index < PLAYER_INV_START) {
            // Machine slot -> player inventory
            if (!moveItemStackTo(sourceStack, PLAYER_INV_START, PLAYER_INV_END, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Player inventory -> best-fit machine slot
            if (isArmor(sourceStack)) {
                if (!moveItemStackTo(sourceStack, MENU_ARMOR, MENU_ARMOR + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (sourceStack.is(com.timewarp.timewarp.init.TimeWarpItems.TEMPORALITE.get())) {
                if (!moveItemStackTo(sourceStack, MENU_TEMPORALITE, MENU_TEMPORALITE + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (sourceStack.is(com.timewarp.timewarp.init.TimeWarpTags.RUNE_CORES)) {
                if (!moveItemStackTo(sourceStack, MENU_RUNE, MENU_RUNE + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY; // nothing else belongs in the Forge
            }
        }

        if (sourceStack.isEmpty()) {
            sourceSlot.set(ItemStack.EMPTY);
        } else {
            sourceSlot.setChanged();
        }
        return copy;
    }

    private boolean isArmor(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.ArmorItem;
    }
}
