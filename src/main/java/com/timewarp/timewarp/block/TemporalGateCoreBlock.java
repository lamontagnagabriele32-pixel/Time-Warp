package com.timewarp.timewarp.block;

import com.timewarp.timewarp.blockentity.TemporalGateCoreBlockEntity;
import com.timewarp.timewarp.init.TimeWarpBlockEntities;
import com.timewarp.timewarp.init.TimeWarpParticles;
import com.timewarp.timewarp.init.TimeWarpSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.Nullable;

/** The Temporal Gate Core — sits in the floor at the centre of the Gate Chamber. */
public class TemporalGateCoreBlock extends BaseEntityBlock {

    public TemporalGateCoreBlock() {
        super(Properties.of()
                .mapColor(MapColor.COLOR_CYAN)
                .strength(-1.0f, 3600000.0f) // unbreakable in survival; creative can still break it
                .sound(SoundType.AMETHYST)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .lightLevel(state -> 6));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return RelicShapes.TEMPORAL_GATE_CORE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof TemporalGateCoreBlockEntity core) {
            player.displayClientMessage(core.describe(server), true);
            com.timewarp.timewarp.network.PlayerActionAnimation.play(player,
                    com.timewarp.timewarp.network.PlayerActionAnimation.Action.INSPECT);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.9;
        double z = pos.getZ() + 0.5;
        if (random.nextInt(5) == 0) {
            level.addParticle(TimeWarpParticles.TEMPORAL_PARTICLE.get(), x, y, z, 0.0, 0.012, 0.0);
        }
        if (random.nextInt(140) == 0) {
            level.playLocalSound(x, y, z, TimeWarpSounds.GATE_AMBIENT.get(), SoundSource.AMBIENT, 0.35f, 0.72f, false);
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TemporalGateCoreBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, TimeWarpBlockEntities.TEMPORAL_GATE_CORE.get(), TemporalGateCoreBlockEntity::serverTick);
    }
}
