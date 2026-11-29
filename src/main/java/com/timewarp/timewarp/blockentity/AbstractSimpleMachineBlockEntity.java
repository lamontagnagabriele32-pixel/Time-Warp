package com.timewarp.timewarp.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RangedWrapper;
import org.jetbrains.annotations.Nullable;

/**
 * Shared base for the mod's simple "legacy smithing table" style machines — two input
 * slots (Input + Material) that combine into an Output preview, exactly like the
 * pre-1.20 Smithing Table: no energy, no animation, no timer. The result is computed
 * live whenever either input changes; picking it up from the output slot consumes one
 * of each input. Subclasses only need to implement {@link #computeResult}.
 * <p>
 * This intentionally does NOT reuse TemporalForgeBlockEntity's pattern — the Forge is a
 * multi-stage animated process and stays as its own thing; this is for the simpler
 * machines (Rune Research Table, Crystal Resonator, Ancient Research Device) that were
 * never anything more than "combine two items."
 */
public abstract class AbstractSimpleMachineBlockEntity extends BlockEntity implements MenuProvider {

    public static final int SLOT_INPUT = 0;
    public static final int SLOT_MATERIAL = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int SLOT_COUNT = 3;

    private boolean updatingResult = false;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (!updatingResult && (slot == SLOT_INPUT || slot == SLOT_MATERIAL)) {
                refreshOutput();
            }
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == SLOT_OUTPUT) return false; // output-only, never manually inserted
            return true;
        }
    };

    // Output is a recipe preview taken through the menu. Automation can supply or remove ingredients.
    private final LazyOptional<IItemHandler> itemHandlerOpt =
            LazyOptional.of(() -> new RangedWrapper(inventory, SLOT_INPUT, SLOT_OUTPUT));

    protected AbstractSimpleMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Return the combined result, or ItemStack.EMPTY if these two inputs don't make anything. */
    protected abstract ItemStack computeResult(ItemStack input, ItemStack material);

    /**
     * Translation key explaining why two filled slots produce nothing, or null when there
     * is no specific reason to give. Read client-side by the screen so the player can see
     * WHY a craft is not available instead of an unexplained empty output slot.
     */
    @Nullable
    public String describeFailure(ItemStack input, ItemStack material) {
        return null;
    }

    protected int materialCost() {
        return 1;
    }

    /** Refreshes after in-place ingredient stack changes made by vanilla menu moves. */
    public void refreshOutput() {
        ItemStack material = inventory.getStackInSlot(SLOT_MATERIAL);
        ItemStack result = material.getCount() >= materialCost()
                ? computeResult(inventory.getStackInSlot(SLOT_INPUT), material) : ItemStack.EMPTY;
        updatingResult = true;
        inventory.setStackInSlot(SLOT_OUTPUT, result);
        updatingResult = false;
    }

    /** Called by the menu's output slot when the player actually takes the result. */
    public void consumeIngredients() {
        inventory.extractItem(SLOT_INPUT, 1, false);
        inventory.extractItem(SLOT_MATERIAL, materialCost(), false);
        refreshOutput();
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            server.playSound(null, worldPosition, com.timewarp.timewarp.init.TimeWarpSounds.MACHINE_ACTIVATE.get(),
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.65f, 0.9f);
            server.sendParticles(com.timewarp.timewarp.init.TimeWarpParticles.TEMPORAL_SPARK.get(),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.95, worldPosition.getZ() + 0.5,
                    6, 0.22, 0.08, 0.22, 0.02);
        }
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    // ---------------------------------------------------------------
    // NBT persistence
    // ---------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Inventory", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inventory.deserializeNBT(tag.getCompound("Inventory"));
        refreshOutput();
    }

    // ---------------------------------------------------------------
    // Sync (only matters for the output preview — inputs sync via the menu's slots
    // while open, and via chunk data otherwise; a full data packet keeps it simple)
    // ---------------------------------------------------------------

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.put("Inventory", inventory.serializeNBT());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        inventory.deserializeNBT(tag.getCompound("Inventory"));
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket pkt) {
        if (pkt.getTag() != null) handleUpdateTag(pkt.getTag());
    }

    // ---------------------------------------------------------------
    // Capabilities
    // ---------------------------------------------------------------

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return itemHandlerOpt.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        itemHandlerOpt.invalidate();
    }

    public void dropContents(net.minecraft.world.level.Level level, BlockPos pos) {
        for (int i = 0; i < SLOT_OUTPUT; i++) {
            net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    inventory.getStackInSlot(i));
        }
    }

    @Nullable
    @Override
    public abstract AbstractContainerMenu createMenu(int windowId, Inventory playerInv, Player player);
}
