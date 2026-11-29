package com.timewarp.timewarp.blockentity;

import com.timewarp.timewarp.init.TimeWarpBlockEntities;
import com.timewarp.timewarp.init.TimeWarpItems;
import com.timewarp.timewarp.init.TimeWarpSounds;
import com.timewarp.timewarp.menu.TemporalForgeMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Stores the Forge's ingredients, energy and animation on the server. */
public class TemporalForgeBlockEntity extends BlockEntity implements Container, MenuProvider {

    public static final int SLOT_INPUT = 0;
    public static final int SLOT_TEMPORALITE = 1;
    public static final int SLOT_RUNE = 2;
    public static final int SLOT_ARMOR = 3;
    public static final int SLOT_OUTPUT = 4;
    public static final int SLOT_COUNT = 5;

    public static final int ENERGY_CAPACITY = 10_000;
    public static final int ENERGY_COST_PER_CRAFT = 2_000;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (processing && level != null && !level.isClientSide) return false;
            return switch (slot) {
                case SLOT_TEMPORALITE -> stack.is(TimeWarpItems.TEMPORALITE.get());
                case SLOT_RUNE -> stack.is(com.timewarp.timewarp.init.TimeWarpTags.RUNE_CORES);
                case SLOT_ARMOR -> stack.getItem() instanceof ArmorItem;
                case SLOT_OUTPUT -> false; // output-only, never manually inserted
                default -> false; // SLOT_INPUT is unused: hoppers/pipes must not fill it
            };
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (processing && slot != SLOT_OUTPUT) return ItemStack.EMPTY;
            return super.extractItem(slot, amount, simulate);
        }
    };

    private final class ForgeEnergy extends EnergyStorage {
        private ForgeEnergy() {
            super(ENERGY_CAPACITY, 500, 0);
        }

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int accepted = super.receiveEnergy(amount, simulate);
            if (accepted > 0 && !simulate) setChanged();
            return accepted;
        }

        private void spend(int amount) {
            energy -= amount;
        }

        private void restore(int stored) {
            energy = net.minecraft.util.Mth.clamp(stored, 0, capacity);
        }
    }

    private final ForgeEnergy energyStorage = new ForgeEnergy();

    private final LazyOptional<IItemHandler> itemHandlerOpt = LazyOptional.of(() -> inventory);
    private final LazyOptional<IEnergyStorage> energyHandlerOpt = LazyOptional.of(() -> energyStorage);

    private ForgeAnimationState state = ForgeAnimationState.IDLE;
    private int stateTicks = 0;
    private boolean processing = false;

    // Exposed to the menu via ContainerData so the GUI can draw progress/energy bars.
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> energyStorage.getEnergyStored();
                case 1 -> energyStorage.getMaxEnergyStored();
                case 2 -> state.ordinal();
                case 3 -> stateTicks;
                case 4 -> state.getDurationTicks();
                case 5 -> processing ? 1 : 0;
                case 6 -> canStartTemporalize() ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Dedicated client menu data receives server slot updates independently.
        }

        @Override
        public int getCount() {
            return 7;
        }
    };

    public TemporalForgeBlockEntity(BlockPos pos, BlockState blockState) {
        super(TimeWarpBlockEntities.TEMPORAL_FORGE.get(), pos, blockState);
    }

    // ---------------------------------------------------------------
    // Temporalize request entry point (called server-side after the
    // client -> server TemporalizeRequestPacket is validated).
    // ---------------------------------------------------------------

    public boolean canStartTemporalize() {
        if (processing || state != ForgeAnimationState.IDLE) return false;
        ItemStack temporalite = inventory.getStackInSlot(SLOT_TEMPORALITE);
        ItemStack rune = inventory.getStackInSlot(SLOT_RUNE);
        ItemStack armor = inventory.getStackInSlot(SLOT_ARMOR);
        return temporalite.is(TimeWarpItems.TEMPORALITE.get())
                && rune.is(com.timewarp.timewarp.init.TimeWarpTags.RUNE_CORES)
                && armor.getItem() instanceof ArmorItem
                && (armor.getTag() == null || !armor.getTag().getBoolean("timewarp_temporalized"))
                && inventory.getStackInSlot(SLOT_OUTPUT).isEmpty()
                && energyStorage.getEnergyStored() >= ENERGY_COST_PER_CRAFT;
    }

    /** Starts a server-side craft and reserves its ingredients until completion. */
    public void startTemporalize(ServerLevel level) {
        if (!canStartTemporalize()) return;
        processing = true;
        state = ForgeAnimationState.CHARGING;
        stateTicks = 0;
        energyStorage.spend(ENERGY_COST_PER_CRAFT);
        setChanged();
        syncToClients();
        level.playSound(null, getBlockPos(), TimeWarpSounds.FORGE_START.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    // ---------------------------------------------------------------
    // Server tick
    // ---------------------------------------------------------------

    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, TemporalForgeBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        if (!be.processing) return;

        be.stateTicks++;
        ForgeAnimationState current = be.state;

        be.onStateTick(serverLevel, current, be.stateTicks);

        if (be.stateTicks >= current.getDurationTicks()) {
            be.advanceState(serverLevel);
        }
    }

    private void advanceState(ServerLevel level) {
        if (state == ForgeAnimationState.COMPLETED) {
            finishTemporalize(level);
            return;
        }
        ForgeAnimationState previous = state;
        state = state.next();
        stateTicks = 0;
        onStateEnter(level, previous, state);
        setChanged();
        syncToClients();
    }

    private void finishTemporalize(ServerLevel level) {
        processing = false;
        if (!inventory.getStackInSlot(SLOT_ARMOR).isEmpty()
                && !inventory.getStackInSlot(SLOT_TEMPORALITE).isEmpty()
                && !inventory.getStackInSlot(SLOT_RUNE).isEmpty()) {
            ItemStack armor = inventory.extractItem(SLOT_ARMOR, 1, false);
            inventory.extractItem(SLOT_TEMPORALITE, 1, false);
            inventory.extractItem(SLOT_RUNE, 1, false);
            ItemStack output = computeOutput(armor);
            if (inventory.getStackInSlot(SLOT_OUTPUT).isEmpty()) {
                inventory.setStackInSlot(SLOT_OUTPUT, output);
            } else {
                // An older save may already contain an output from a previous craft.
                net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX() + 0.5,
                        worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, output);
            }
        }

        state = ForgeAnimationState.IDLE;
        stateTicks = 0;
        setChanged();
        syncToClients();
        level.playSound(null, getBlockPos(), TimeWarpSounds.FORGE_COMPLETE.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
        // Advancement: credit every player standing near the Forge when it completes.
        {
            for (net.minecraft.server.level.ServerPlayer sp : level.players()) {
                if (sp.distanceToSqr(getBlockPos().getX() + 0.5, getBlockPos().getY() + 0.5, getBlockPos().getZ() + 0.5) <= 64) {
                    com.timewarp.timewarp.advancement.SimpleEventTrigger.FORGE_COMPLETED.trigger(sp);
                }
            }
        }
    }

    public static ItemStack computeOutput(ItemStack armor) {
        ItemStack result = armor.copy();
        CompoundTag tag = result.getOrCreateTag();
        tag.putBoolean("timewarp_temporalized", true);
        var enchantment = com.timewarp.timewarp.init.TimeWarpEnchantments.TIME_WARP.get();
        if (net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(enchantment, result) == 0) {
            result.enchant(enchantment, 1);
        }

        result.setHoverName(Component.translatable("item.timewarp.temporalized_armor.name", armor.getHoverName())
                .withStyle(net.minecraft.ChatFormatting.AQUA));

        CompoundTag display = tag.getCompound("display");
        ListTag lore = display.getList("Lore", net.minecraft.nbt.Tag.TAG_STRING);
        lore.add(StringTag.valueOf(Component.Serializer.toJson(
                Component.translatable("item.timewarp.temporalized_armor.lore").withStyle(net.minecraft.ChatFormatting.DARK_AQUA, net.minecraft.ChatFormatting.ITALIC))));
        display.put("Lore", lore);
        tag.put("display", display);

        return result;
    }

    // ---------------------------------------------------------------
    // Per-state effects (particles/sound hooks). Kept intentionally light —
    // real particle art and SFX files are not part of this phase; the
    // ParticleTypes/SoundEvents referenced here are registered and will
    // "just work" once the corresponding assets are added.
    // ---------------------------------------------------------------

    private void onStateEnter(ServerLevel level, ForgeAnimationState previous, ForgeAnimationState entered) {
        BlockPos pos = getBlockPos();
        double cx = pos.getX() + 0.5, cy = pos.getY() + 1.0, cz = pos.getZ() + 0.5;
        switch (entered) {
            case RUNE_1, RUNE_2, RUNE_3, RUNE_4 ->
                    level.playSound(null, pos, TimeWarpSounds.RUNE_ACTIVATE.get(), SoundSource.BLOCKS, 0.8f, 1.0f + (entered.ordinal() * 0.05f));
            case CORE_CHARGE ->
                    level.playSound(null, pos, TimeWarpSounds.CORE_CHARGE.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
            case ENERGY_CHANNELS ->
                    level.playSound(null, pos, TimeWarpSounds.ENERGY_CHARGE.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
            case INNER_RING, OUTER_RING ->
                    level.playSound(null, pos, TimeWarpSounds.RING_ROTATE.get(), SoundSource.BLOCKS, 0.8f, 1.0f);
            case CONVERGENCE ->
                    level.playSound(null, pos, TimeWarpSounds.CONVERGENCE.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
            case MAXIMUM_POWER ->
                    level.playSound(null, pos, TimeWarpSounds.MAXIMUM_POWER.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
            case TEMPORAL_PULSE -> {
                level.playSound(null, pos, TimeWarpSounds.TEMPORAL_PULSE.get(), SoundSource.BLOCKS, 1.2f, 1.0f);
                level.sendParticles(com.timewarp.timewarp.init.TimeWarpParticles.TEMPORAL_PARTICLE.get(), cx, cy, cz, 16, 0.4, 0.4, 0.4, 0.05);
            }
            default -> { /* no dedicated cue for this state yet */ }
        }
    }

    private void onStateTick(ServerLevel level, ForgeAnimationState current, int ticksInState) {
        // Light, throttled per-tick particles while a state is active — never every tick for
        // every state, to keep this cheap (see PERFORMANCE requirements).
        if (ticksInState % 4 != 0) return;
        BlockPos pos = getBlockPos();
        double cx = pos.getX() + 0.5, cy = pos.getY() + 1.0, cz = pos.getZ() + 0.5;
        ParticleOptions particle = switch (current) {
            case CHARGING -> com.timewarp.timewarp.init.TimeWarpParticles.TEMPORAL_SPARK.get();
            case RUNE_1, RUNE_2, RUNE_3, RUNE_4, ENERGY_CHANNELS, CONVERGENCE, MAXIMUM_POWER ->
                    com.timewarp.timewarp.init.TimeWarpParticles.TEMPORAL_SPARK.get();
            default -> null;
        };
        if (particle != null) {
            level.sendParticles(particle, cx, cy, cz, 2, 0.25, 0.25, 0.25, 0.02);
        }
    }

    // ---------------------------------------------------------------
    // Client sync
    // ---------------------------------------------------------------

    private void syncToClients() {
        if (level != null && !level.isClientSide) {
            var block = getBlockState();
            var lit = com.timewarp.timewarp.block.TemporalForgeBlock.LIT;
            if (block.getValue(lit) != processing) {
                level.setBlock(getBlockPos(), block.setValue(lit, processing), 3);
            } else {
                level.sendBlockUpdated(getBlockPos(), block, block, 3);
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveClientState(tag);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        loadClientState(tag);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket pkt) {
        if (pkt.getTag() != null) {
            loadClientState(pkt.getTag());
        }
    }

    private void saveClientState(CompoundTag tag) {
        tag.putInt("State", state.ordinal());
        tag.putInt("StateTicks", stateTicks);
        tag.putBoolean("Processing", processing);
        tag.putInt("Energy", energyStorage.getEnergyStored());
    }

    private void loadClientState(CompoundTag tag) {
        state = ForgeAnimationState.byId(tag.getInt("State"));
        stateTicks = tag.getInt("StateTicks");
        processing = tag.getBoolean("Processing");
        energyStorage.restore(tag.getInt("Energy"));
    }

    // ---------------------------------------------------------------
    // NBT persistence
    // ---------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Inventory", inventory.serializeNBT());
        tag.putInt("Energy", energyStorage.getEnergyStored());
        tag.putInt("State", state.ordinal());
        tag.putInt("StateTicks", stateTicks);
        tag.putBoolean("Processing", processing);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inventory.deserializeNBT(tag.getCompound("Inventory"));
        energyStorage.restore(tag.getInt("Energy"));
        state = ForgeAnimationState.byId(tag.getInt("State"));
        stateTicks = tag.getInt("StateTicks");
        processing = tag.getBoolean("Processing");
    }

    // ---------------------------------------------------------------
    // Capabilities
    // ---------------------------------------------------------------

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return itemHandlerOpt.cast();
        }
        if (cap == ForgeCapabilities.ENERGY) {
            return energyHandlerOpt.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        itemHandlerOpt.invalidate();
        energyHandlerOpt.invalidate();
    }

    // ---------------------------------------------------------------
    // Menu plumbing
    // ---------------------------------------------------------------

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public ContainerData getContainerData() {
        return data;
    }

    public ForgeAnimationState getState() {
        return state;
    }

    public boolean isProcessing() {
        return processing;
    }

    public AbstractContainerMenu createMenu(int windowId, Inventory playerInv, Player player) {
        return new TemporalForgeMenu(windowId, playerInv, this, data);
    }

    public Component getDisplayName() {
        return Component.translatable("block.timewarp.temporal_forge");
    }

    // ---- net.minecraft.world.Container passthrough (kept in sync with the ItemStackHandler
    // so the vanilla-style Menu/slot plumbing and any external inventory-reading mod works) ----

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!inventory.getStackInSlot(i).isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return inventory.getStackInSlot(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return inventory.extractItem(slot, amount, false);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeItem(slot, inventory.getStackInSlot(slot).getCount());
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (!processing) inventory.setStackInSlot(slot, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        if (level == null || !level.hasChunkAt(worldPosition) || level.getBlockEntity(worldPosition) != this) return false;
        return player.distanceToSqr(getBlockPos().getX() + 0.5, getBlockPos().getY() + 0.5, getBlockPos().getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            inventory.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    public void dropContents(net.minecraft.world.level.Level level, BlockPos pos) {
        for (int i = 0; i < SLOT_COUNT; i++) {
            net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    inventory.getStackInSlot(i));
        }
    }
}
