package com.timewarp.timewarp.blockentity;

import com.timewarp.timewarp.init.TimeWarpBlockEntities;
import com.timewarp.timewarp.init.TimeWarpParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The Temporal Fracture's own BlockEntity. Ownership is deliberately split from
 * {@link TemporalGateCoreBlockEntity}: the Core decides *when* the Fracture should
 * exist and how open it currently is (spec section 19, "GATE ACTIVATION"), while this
 * class only owns *how that state looks and sounds* once it exists -- growth-scaled
 * rendering (see client.renderer.TemporalGateRenderer) and ambient fragment particles.
 * <p>
 * No persisted activation logic here on purpose: if the block itself is ever removed
 * and replaced (e.g. after a /setblock during testing), it should just resume at
 * whatever growth the Core last pushed on the next tick rather than carrying any of
 * its own state across that -- the Core is the single source of truth.
 */
public class TemporalGateBlockEntity extends BlockEntity {

    // -----------------------------------------------------------------
    // Growth (0 = just appeared / fully collapsed, 1 = fully stable)
    // -----------------------------------------------------------------

    /**
     * Set exclusively by {@link TemporalGateCoreBlockEntity} as it advances through
     * FRACTURE_APPEARING -> FRACTURE_EXPANDING -> FRACTURE_STABLE (and the reverse on
     * FRACTURE_COLLAPSING). Read by both the client renderer (to scale the shard
     * geometry) and this class's own particle emission (denser once more "open").
     */
    private float growth = 0.0f;

    public TemporalGateBlockEntity(BlockPos pos, BlockState state) {
        super(TimeWarpBlockEntities.TEMPORAL_GATE.get(), pos, state);
    }

    // ===================================================================
    // Growth accessor -- setter pushes a client sync, matching how every
    // other synced field in this update (Forge energy, Gate Core power) works.
    // ===================================================================

    public float getGrowth() {
        return growth;
    }

    public void setGrowth(float growth) {
        float clamped = Math.max(0.0f, Math.min(1.0f, growth));
        if (clamped == this.growth) return;
        this.growth = clamped;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    // ===================================================================
    // Ambient particles while the Fracture exists
    // ===================================================================

    public static void serverTick(Level level, BlockPos pos, BlockState state, TemporalGateBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!GateActivationState.GATE_OPENING_ENABLED) {
            serverLevel.removeBlock(pos, false);
            return;
        }
        if (be.growth <= 0.0f) return; // nothing to emit while fully collapsed
        if (serverLevel.getGameTime() % 5 != 0) return;

        RandomSource random = serverLevel.getRandom();
        double cx = pos.getX() + 0.5, cy = pos.getY() + 0.5, cz = pos.getZ() + 0.5;

        // Fragment count scales with growth so the Fracture visibly "wakes up" as it
        // expands rather than emitting at full density the instant it appears.
        int fragmentCount = 1 + Math.round(be.growth * 3);
        serverLevel.sendParticles(TimeWarpParticles.TEMPORAL_FRAGMENT.get(), cx, cy, cz, fragmentCount, 0.3, 0.3, 0.3, 0.02);

        if (random.nextInt(3) == 0) {
            serverLevel.sendParticles(TimeWarpParticles.TEMPORAL_PARTICLE.get(), cx, cy, cz, 1, 0.1, 0.2, 0.1, 0.01);
        }
    }

    // ===================================================================
    // Persistence + client sync
    // ===================================================================

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("Growth", growth);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        growth = tag.getFloat("Growth");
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
        tag.putFloat("Growth", growth);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        growth = tag.getFloat("Growth");
    }
}
