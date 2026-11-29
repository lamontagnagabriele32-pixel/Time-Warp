package com.timewarp.timewarp.blockentity;

import com.timewarp.timewarp.block.RuneCoreBlock;
import com.timewarp.timewarp.advancement.SimpleEventTrigger;
import com.timewarp.timewarp.init.TimeWarpBlockEntities;
import com.timewarp.timewarp.init.TimeWarpBlocks;
import com.timewarp.timewarp.init.TimeWarpParticles;
import com.timewarp.timewarp.init.TimeWarpSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * The Temporal Gate Core sits in the floor at the centre of the Gate Chamber. It scans
 * a fixed radius around itself for the four Rune Core variants and, once all four are
 * simultaneously active, drives the {@link GateActivationState} sequence described in
 * spec section 19 ("GATE ACTIVATION") instead of teleporting straight to a fully-open
 * Gate the instant the 4th rune lights up.
 * <p>
 * Previous behaviour (kept only as history for anyone reading old builds/diffs): the
 * Gate block was placed and removed as a single atomic step the moment {@code power}
 * crossed the 4 threshold. That satisfied the *trigger condition* in the spec but not
 * the actual multi-beat activation *process* -- nothing played out over time, and the
 * four Rune types never got an individual reaction. This class now owns that process;
 * the Gate block itself ({@link TemporalGateBlockEntity}) only owns its own visual
 * growth and ambient particles once it exists.
 */
public class TemporalGateCoreBlockEntity extends BlockEntity {

    private static final int LEGACY_SCAN_RADIUS = 6;
    private static final int SHRINE_DISTANCE = 11;
    private static final GateActivationState[] SHRINE_ORDER = {
            GateActivationState.STABILITY_REACT, GateActivationState.FLOW_REACT,
            GateActivationState.ECHO_REACT, GateActivationState.CONVERGENCE_REACT
    };
    private static final int SCAN_INTERVAL_TICKS = 20;

    // -----------------------------------------------------------------
    // Rune Core discovery
    // -----------------------------------------------------------------

    /** Which RuneCoreBlock registry entry corresponds to which activation-sequence step. */
    private static final Map<GateActivationState, RegistryObject<Block>> REACTION_BLOCK = new EnumMap<>(GateActivationState.class);
    static {
        REACTION_BLOCK.put(GateActivationState.STABILITY_REACT, TimeWarpBlocks.RUNE_CORE_STABILITY);
        REACTION_BLOCK.put(GateActivationState.FLOW_REACT, TimeWarpBlocks.RUNE_CORE_FLOW);
        REACTION_BLOCK.put(GateActivationState.ECHO_REACT, TimeWarpBlocks.RUNE_CORE_ECHO);
        REACTION_BLOCK.put(GateActivationState.CONVERGENCE_REACT, TimeWarpBlocks.RUNE_CORE_CONVERGENCE);
    }

    private int power = 0; // 0..4, how many of the four Rune Cores are currently active
    private int scanCooldown = 0;
    private int presentRunes;

    /** Positions of the active Rune Cores found on the last scan, keyed by their reaction step. */
    private final Map<GateActivationState, BlockPos> runePositions = new EnumMap<>(GateActivationState.class);

    // -----------------------------------------------------------------
    // Activation sequence state
    // -----------------------------------------------------------------

    private GateActivationState activationState = GateActivationState.IDLE;
    private int stateTicks = 0;

    public TemporalGateCoreBlockEntity(BlockPos pos, BlockState state) {
        super(TimeWarpBlockEntities.TEMPORAL_GATE_CORE.get(), pos, state);
    }

    // ===================================================================
    // Server tick: scanning + sequence advancement
    // ===================================================================

    public static void serverTick(Level level, BlockPos pos, BlockState state, TemporalGateCoreBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        if (be.scanCooldown-- <= 0) {
            be.scanCooldown = SCAN_INTERVAL_TICKS;
            be.rescan(serverLevel);
            if (be.presentRunes == 4) {
                var chamber = new AABB(pos).inflate(14, 0, 14).expandTowards(0, 9, 0);
                for (var player : serverLevel.getEntitiesOfClass(ServerPlayer.class,
                        chamber.move(0, -3, 0))) {
                    SimpleEventTrigger.CHAMBER_DISCOVERED.trigger(player);
                }
            }
        }

        be.tickActivation(serverLevel);
    }

    /**
     * Counts active Rune Cores nearby and records each one's position by type, so the
     * per-rune reaction steps (STABILITY_REACT etc.) and the energy-crossing effect
     * have a real world position to play their sound/particles at instead of guessing.
     */
    private void rescan(ServerLevel level) {
        runePositions.clear();
        presentRunes = 0;

        // Jigsaw placement rotates the entire shrine sequence around the centre.
        // Count matching positions in each orientation, including inactive cores.
        Map<GateActivationState, BlockPos> active = new EnumMap<>(GateActivationState.class);
        for (Direction north : Direction.Plane.HORIZONTAL) {
            active.clear();
            int present = 0;
            Direction wall = north;
            for (GateActivationState shrine : SHRINE_ORDER) {
                BlockPos pos = worldPosition.relative(wall, SHRINE_DISTANCE);
                wall = wall.getClockWise();
                if (!level.hasChunkAt(pos)) continue;
                BlockState state = level.getBlockState(pos);
                if (!state.is(REACTION_BLOCK.get(shrine).get())) continue;
                present++;
                if (state.getValue(RuneCoreBlock.ACTIVE)) active.put(shrine, pos);
            }
            if (present > presentRunes) {
                presentRunes = present;
                runePositions.clear();
                runePositions.putAll(active);
            }
        }

        // Older templates used a compact four-corner arrangement and no saved layout ID.
        if (presentRunes == 0) scanLegacyRunes(level);

        int newPower = runePositions.size();
        if (newPower != power) {
            power = newPower;
            setChanged();
            syncToClients();
        }
    }

    private void scanLegacyRunes(ServerLevel level) {
        var present = java.util.EnumSet.noneOf(GateActivationState.class);
        for (BlockPos pos : BlockPos.betweenClosed(
                worldPosition.offset(-LEGACY_SCAN_RADIUS, -2, -LEGACY_SCAN_RADIUS),
                worldPosition.offset(LEGACY_SCAN_RADIUS, 4, LEGACY_SCAN_RADIUS))) {
            if (!level.hasChunkAt(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof RuneCoreBlock)) continue;
            for (var entry : REACTION_BLOCK.entrySet()) {
                if (!state.is(entry.getValue().get())) continue;
                present.add(entry.getKey());
                if (state.getValue(RuneCoreBlock.ACTIVE)) {
                    runePositions.putIfAbsent(entry.getKey(), pos.immutable());
                }
                break;
            }
        }
        presentRunes = present.size();
    }

    public net.minecraft.network.chat.Component describe(ServerLevel level) {
        rescan(level);
        return net.minecraft.network.chat.Component.translatable(
                "block.timewarp.temporal_gate_core.status", presentRunes, power);
    }

    /**
     * Drives {@link GateActivationState} forward exactly like {@code TemporalForgeBlockEntity}
     * drives {@link ForgeAnimationState}: fixed-duration steps, one state transition per
     * tick loop, each transition firing its own one-shot sound/particle/world effect.
     */
    private void tickActivation(ServerLevel level) {
        // Starting condition: all four runes active and nothing already in progress.
        if (activationState == GateActivationState.IDLE) {
            if (power >= 4) {
                enterState(level, GateActivationState.STABILITY_REACT);
                awardNearby(level, com.timewarp.timewarp.advancement.SimpleEventTrigger.ALL_RUNES_ACTIVATED);
            }
            return;
        }

        // Interruption: a rune dropped out before the Fracture physically exists yet.
        // Rather than leaving the sequence half-finished, abort cleanly back to IDLE --
        // the next full 4-rune scan will restart the whole sequence from the top.
        if (power < 4 && !activationState.gateBlockShouldExist()) {
            enterState(level, GateActivationState.IDLE);
            return;
        }

        // Interruption: the Fracture already exists (stable or still expanding) but a
        // rune has since gone dark -- collapse it back down instead of leaving it open.
        if (power < 4 && (activationState == GateActivationState.FRACTURE_STABLE
                || activationState == GateActivationState.FRACTURE_EXPANDING)) {
            enterState(level, GateActivationState.FRACTURE_COLLAPSING);
            return;
        }

        // Ongoing per-tick effects for the current state (energy trail, growth ramp,
        // ambient hum) -- separate from the one-shot effects fired in enterState().
        tickCurrentStateEffects(level);

        // FRACTURE_STABLE has no duration; it simply holds until power drops.
        if (activationState.getDurationTicks() == 0) return;

        stateTicks++;
        if (stateTicks >= activationState.getDurationTicks()) {
            // 3.0.0 scope: the Gate never opens. Charging ends in SEALED instead.
            if (activationState == GateActivationState.CORE_CHARGING && !GateActivationState.GATE_OPENING_ENABLED) {
                enterState(level, GateActivationState.SEALED);
            } else {
                enterState(level, activationState.next());
            }
        }
        setChanged();
    }

    // ===================================================================
    // State transitions (one-shot effects fired exactly once per transition)
    // ===================================================================

    private void enterState(ServerLevel level, GateActivationState newState) {
        activationState = newState;
        stateTicks = 0;
        BlockPos corePos = getBlockPos();

        switch (newState) {
            case STABILITY_REACT, FLOW_REACT, ECHO_REACT, CONVERGENCE_REACT -> playRuneReaction(level, newState);

            case ENERGY_CROSSING ->
                    level.playSound(null, corePos, TimeWarpSounds.GATE_POWER.get(), SoundSource.BLOCKS, 1.0f, 1.0f);

            case CORE_CHARGING -> {
                level.playSound(null, corePos, TimeWarpSounds.GATE_POWER.get(), SoundSource.BLOCKS, 1.2f, 1.3f);
                level.sendParticles(ParticleTypes.END_ROD,
                        corePos.getX() + 0.5, corePos.getY() + 0.6, corePos.getZ() + 0.5, 12, 0.2, 0.1, 0.2, 0.02);
            }

            case FRACTURE_APPEARING -> {
                BlockPos gatePos = corePos.above(2);
                if (level.getBlockState(gatePos).isAir()) {
                    level.setBlock(gatePos, TimeWarpBlocks.TEMPORAL_GATE.get().defaultBlockState(), 3);
                }
                setGateGrowth(level, gatePos, 0.0f);
                level.playSound(null, corePos, TimeWarpSounds.GATE_ACTIVATE.get(), SoundSource.BLOCKS, 1.2f, 1.0f);
                level.playSound(null, corePos, TimeWarpSounds.TEMPORAL_FRACTURE.get(), SoundSource.AMBIENT, 1.0f, 1.0f);
            }

            case FRACTURE_STABLE -> setGateGrowth(level, corePos.above(2), 1.0f);

            case SEALED -> {
                // The Core answers, but stays shut: reward nearby players with the advancement.
                level.playSound(null, corePos, TimeWarpSounds.GATE_POWER.get(), SoundSource.BLOCKS, 0.6f, 0.6f);
                level.sendParticles(ParticleTypes.END_ROD,
                        corePos.getX() + 0.5, corePos.getY() + 1.0, corePos.getZ() + 0.5, 20, 0.3, 0.4, 0.3, 0.02);
                awardNearby(level, com.timewarp.timewarp.advancement.SimpleEventTrigger.GATE_SEALED_RESPONSE);
            }

            case FRACTURE_COLLAPSING ->
                    level.playSound(null, corePos, TimeWarpSounds.TEMPORAL_FRACTURE.get(), SoundSource.AMBIENT, 0.8f, 0.7f);

            case IDLE -> {
                // Reached either from FRACTURE_COLLAPSING finishing, or from an early abort.
                BlockPos gatePos = corePos.above(2);
                if (level.getBlockState(gatePos).is(TimeWarpBlocks.TEMPORAL_GATE.get())) {
                    level.removeBlock(gatePos, false);
                }
            }

            default -> { /* no one-shot effect for this state */ }
        }

        setChanged();
        syncToClients();
    }

    private void awardNearby(ServerLevel level, com.timewarp.timewarp.advancement.SimpleEventTrigger criterion) {
        for (var player : level.players()) {
            if (player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                    worldPosition.getZ() + 0.5) <= 400) {
                criterion.trigger(player);
            }
        }
    }

    private void playRuneReaction(ServerLevel level, GateActivationState reactionState) {
        BlockPos runePos = runePositions.get(reactionState);
        if (runePos == null) return; // rune vanished between scans -- the interruption check above will catch it
        level.playSound(null, runePos, TimeWarpSounds.RUNE_RESONANCE.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
        level.sendParticles(TimeWarpParticles.TEMPORAL_PARTICLE.get(),
                runePos.getX() + 0.5, runePos.getY() + 0.7, runePos.getZ() + 0.5, 16, 0.25, 0.25, 0.25, 0.03);
    }

    // ===================================================================
    // Continuous per-tick effects while a state is in progress
    // ===================================================================

    private void tickCurrentStateEffects(ServerLevel level) {
        BlockPos corePos = getBlockPos();

        switch (activationState) {
            case ENERGY_CROSSING -> {
                // Steps 5-6 of the spec: energy leaves each rune and crosses the chamber
                // toward the Core. A cheap directional particle trail, throttled to every
                // 4th tick per rune per the PERFORMANCE requirement (no per-tick spam).
                if (level.getGameTime() % 4 != 0) return;
                double progress = stateTicks / (double) Math.max(1, activationState.getDurationTicks());
                for (BlockPos runePos : runePositions.values()) {
                    double x = runePos.getX() + 0.5 + (corePos.getX() - runePos.getX()) * progress;
                    double y = runePos.getY() + 0.6 + (corePos.getY() - runePos.getY()) * progress;
                    double z = runePos.getZ() + 0.5 + (corePos.getZ() - runePos.getZ()) * progress;
                    level.sendParticles(TimeWarpParticles.TEMPORAL_SPARK.get(), x, y, z, 1, 0.02, 0.02, 0.02, 0.0);
                }
            }

            case FRACTURE_EXPANDING -> {
                float progress = Math.min(1.0f, stateTicks / (float) activationState.getDurationTicks());
                setGateGrowth(level, corePos.above(2), progress);
            }

            case FRACTURE_STABLE -> {
                // Ambient hum, sparse per the PERFORMANCE requirement (not every tick).
                if (level.getGameTime() % 100 == 0) {
                    level.playSound(null, corePos, TimeWarpSounds.GATE_AMBIENT.get(), SoundSource.AMBIENT, 0.6f, 1.0f);
                }
            }

            case FRACTURE_COLLAPSING -> {
                float progress = 1.0f - Math.min(1.0f, stateTicks / (float) activationState.getDurationTicks());
                setGateGrowth(level, corePos.above(2), progress);
            }

            default -> { /* REACT/CHARGING/IDLE steps have no continuous per-tick effect */ }
        }
    }

    /** Pushes the current growth factor into the Gate's own BlockEntity, if it exists there. */
    private void setGateGrowth(ServerLevel level, BlockPos gatePos, float growth) {
        if (level.getBlockEntity(gatePos) instanceof TemporalGateBlockEntity gateBe) {
            gateBe.setGrowth(growth);
        }
    }

    private void syncToClients() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    // ===================================================================
    // Accessors
    // ===================================================================

    public int getPower() {
        return power;
    }

    /** Kept for anything external that only cares about the binary open/closed question. */
    public boolean isGateOpen() {
        return activationState == GateActivationState.FRACTURE_STABLE
                || activationState == GateActivationState.FRACTURE_EXPANDING;
    }

    public GateActivationState getActivationState() {
        return activationState;
    }

    // ===================================================================
    // Persistence + client sync
    // ===================================================================

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Power", power);
        tag.putInt("ActivationState", activationState.ordinal());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        power = tag.getInt("Power");
        activationState = GateActivationState.byId(tag.getInt("ActivationState"));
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
        tag.putInt("Power", power);
        tag.putInt("ActivationState", activationState.ordinal());
        tag.putInt("StateTicks", stateTicks);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        power = tag.getInt("Power");
        activationState = GateActivationState.byId(tag.getInt("ActivationState"));
        stateTicks = tag.getInt("StateTicks");
        if (!GateActivationState.GATE_OPENING_ENABLED && activationState.gateBlockShouldExist()) {
            activationState = GateActivationState.SEALED;
            stateTicks = 0;
        }
    }
}
