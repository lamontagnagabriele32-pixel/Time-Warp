package com.timewarp.timewarp.block;

import com.timewarp.timewarp.init.TimeWarpSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Four relics with independent server-authoritative block states. */
public class RuneCoreBlock extends Block {

    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private final float soundPitch;
    private final VoxelShape shape;

    public RuneCoreBlock(float soundPitch, VoxelShape shape) {
        super(Properties.of()
                .mapColor(MapColor.COLOR_CYAN)
                .strength(-1.0f, 3600000.0f) // unbreakable in survival; creative can still break it
                .requiresCorrectToolForDrops()
                .sound(net.minecraft.world.level.block.SoundType.DEEPSLATE_TILES)
                .lightLevel(state -> state.getValue(ACTIVE) ? 10 : 0)
                .noOcclusion());
        this.soundPitch = soundPitch;
        this.shape = shape;
        registerDefaultState(getStateDefinition().any().setValue(ACTIVE, false));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    public boolean isActive(BlockState state) {
        return state.getValue(ACTIVE);
    }

    /** Server-side only. Idempotent — activating an already-active core is a harmless no-op. */
    public void activate(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getValue(ACTIVE)) return;
        level.setBlock(pos, state.setValue(ACTIVE, true), 3);
        level.playSound(null, pos, TimeWarpSounds.RUNE_ACTIVATE.get(), SoundSource.BLOCKS, 1.0f, soundPitch);
        level.sendParticles(com.timewarp.timewarp.init.TimeWarpParticles.TEMPORAL_PARTICLE.get(),
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.04);
    }

    /** Right-click activates an inactive core and fires the matching advancements. */
    @Override
    public net.minecraft.world.InteractionResult use(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand,
            net.minecraft.world.phys.BlockHitResult hit) {
        if (level.isClientSide) return net.minecraft.world.InteractionResult.SUCCESS;
        if (state.getValue(ACTIVE)) return net.minecraft.world.InteractionResult.PASS;
        activate((ServerLevel) level, pos, state);
        com.timewarp.timewarp.network.PlayerActionAnimation.play(player,
                com.timewarp.timewarp.network.PlayerActionAnimation.Action.RUNE);
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.timewarp.timewarp.advancement.SimpleEventTrigger.RUNE_ACTIVATED.trigger(sp);
        }
        return net.minecraft.world.InteractionResult.CONSUME;
    }

    public void deactivate(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.getValue(ACTIVE)) return;
        level.setBlock(pos, state.setValue(ACTIVE, false), 3);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE)) return;
        // Sparse ambient particles + occasional hum — cheap, throttled, matches the
        // PERFORMANCE requirement of not spawning particles/sound every tick.
        if (random.nextInt(8) == 0) {
            level.addParticle(com.timewarp.timewarp.init.TimeWarpParticles.TEMPORAL_PARTICLE.get(),
                    pos.getX() + 0.3 + random.nextDouble() * 0.4,
                    pos.getY() + 0.6 + random.nextDouble() * 0.3,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4,
                    0.0, 0.01, 0.0);
        }
        if (random.nextInt(200) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    TimeWarpSounds.RUNE_HUM.get(), SoundSource.BLOCKS, 0.5f, soundPitch, false);
        }
    }
}
