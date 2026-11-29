package com.timewarp.timewarp.blockentity;

import com.timewarp.timewarp.block.TemporalEnergyCellBlock;
import com.timewarp.timewarp.init.TimeWarpBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/**
 * BlockEntity backing {@link TemporalEnergyCellBlock}. Covers every point spec section
 * 11 asks for: capacity, stored energy, consumption/recharge behaviour, state,
 * persistence, sync and visual feedback.
 * <p>
 * Charging: anything that can push Forge-energy (a generator, another mod's cable,
 * a player holding an energy item against it, etc.) charges this like any standard
 * {@link IEnergyStorage} receiver — no custom logic needed there, that's what the
 * capability contract is for.
 * <p>
 * Discharging: rather than being a passive battery that only gives energy up when
 * something actively pulls from it (which would make it useless next to a machine
 * that only ever pulls, like {@code TemporalForgeBlockEntity}, unless that machine
 * remembers to ask), this cell actively pushes a small amount to every orthogonally
 * adjacent block that exposes {@link IEnergyStorage} and can currently receive, once
 * per tick, capped by {@link #MAX_TRANSFER_PER_TICK} — the same "active battery"
 * behaviour most tech mods use for a standalone storage block.
 */
public class TemporalEnergyCellBlockEntity extends BlockEntity {

    public static final int CAPACITY = 50_000;
    public static final int MAX_TRANSFER_PER_TICK = 1_000;

    private final class CellEnergy extends EnergyStorage {
        private CellEnergy() {
            super(CAPACITY, MAX_TRANSFER_PER_TICK, MAX_TRANSFER_PER_TICK);
        }

        private void restore(int value) {
            energy = net.minecraft.util.Mth.clamp(value, 0, capacity);
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int received = super.receiveEnergy(maxReceive, simulate);
            if (!simulate && received > 0) onEnergyChanged();
            return received;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            int extracted = super.extractEnergy(maxExtract, simulate);
            if (!simulate && extracted > 0) onEnergyChanged();
            return extracted;
        }
    }

    private final CellEnergy energyStorage = new CellEnergy();
    private final LazyOptional<IEnergyStorage> energyHandlerOpt = LazyOptional.of(() -> energyStorage);

    /** Throttles the CHARGED blockstate flip so it only updates on an actual 0<->nonzero crossing. */
    private boolean lastChargedFlag = false;

    public TemporalEnergyCellBlockEntity(BlockPos pos, BlockState state) {
        super(TimeWarpBlockEntities.TEMPORAL_ENERGY_CELL.get(), pos, state);
    }

    // ===================================================================
    // Server tick: push energy outward to neighbours
    // ===================================================================

    public static void serverTick(Level level, BlockPos pos, BlockState state, TemporalEnergyCellBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (be.energyStorage.getEnergyStored() <= 0) return;

        int remaining = Math.min(MAX_TRANSFER_PER_TICK, be.energyStorage.getEnergyStored());
        for (Direction direction : Direction.values()) {
            if (remaining == 0) break;
            BlockPos neighbourPos = pos.relative(direction);
            if (!serverLevel.hasChunkAt(neighbourPos)) continue;
            BlockEntity neighbour = serverLevel.getBlockEntity(neighbourPos);
            // A row of storage cells should keep its charge until a consumer is connected.
            if (neighbour == null || neighbour instanceof TemporalEnergyCellBlockEntity) continue;

            IEnergyStorage target = neighbour.getCapability(
                    ForgeCapabilities.ENERGY, direction.getOpposite()).orElse(null);
            if (target == null || !target.canReceive()) continue;
            int accepted = target.receiveEnergy(remaining, false);
            be.energyStorage.extractEnergy(accepted, false);
            remaining -= accepted;
        }
    }

    // ===================================================================
    // State change -> blockstate CHARGED flip + persistence + sync
    // ===================================================================

    private void onEnergyChanged() {
        setChanged();

        boolean chargedNow = energyStorage.getEnergyStored() > 0;
        if (chargedNow != lastChargedFlag && level != null && !level.isClientSide) {
            lastChargedFlag = chargedNow;
            BlockState current = getBlockState();
            level.setBlock(getBlockPos(), current.setValue(TemporalEnergyCellBlock.CHARGED, chargedNow), 3);
        }

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 2);
        }
    }

    // ===================================================================
    // Accessors (used by the block's right-click status message)
    // ===================================================================

    /** FE gained per Temporalite right-clicked onto the cell. */
    public static final int FE_PER_TEMPORALITE = 5_000;

    /**
     * Adds energy directly (used by the Temporalite refuel interaction). The standard
     * receive path is capped at MAX_TRANSFER_PER_TICK per call, so this feeds it in
     * chunks. Returns how much was actually stored.
     */
    public int insertDirect(int amount) {
        int total = 0;
        while (total < amount) {
            int accepted = energyStorage.receiveEnergy(Math.min(MAX_TRANSFER_PER_TICK, amount - total), false);
            if (accepted <= 0) break;
            total += accepted;
        }
        return total;
    }

    public int getEnergyStored() {
        return energyStorage.getEnergyStored();
    }

    public int getMaxEnergyStored() {
        return energyStorage.getMaxEnergyStored();
    }

    // ===================================================================
    // Capabilities
    // ===================================================================

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY) {
            return energyHandlerOpt.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyHandlerOpt.invalidate();
    }

    public void invalidateCapability() {
        energyHandlerOpt.invalidate();
    }

    // ===================================================================
    // Persistence + client sync
    // ===================================================================

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Energy", energyStorage.getEnergyStored());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        energyStorage.restore(tag.getInt("Energy"));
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

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Energy", energyStorage.getEnergyStored());
        tag.putBoolean("LastCharged", lastChargedFlag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energyStorage.restore(tag.getInt("Energy"));
        lastChargedFlag = tag.getBoolean("LastCharged");
    }
}
