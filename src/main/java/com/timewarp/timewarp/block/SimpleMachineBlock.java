package com.timewarp.timewarp.block;

import com.timewarp.timewarp.blockentity.AbstractSimpleMachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;

/**
 * Shared block class for the three "legacy smithing" style machines (Rune Research
 * Table, Crystal Resonator, Ancient Research Device). No ticker — these are purely
 * event-driven (the BlockEntity recomputes its output the moment a slot changes), so
 * there's no per-tick work to do, unlike the Temporal Forge.
 */
public class SimpleMachineBlock extends BaseEntityBlock {

    private final BiFunction<BlockPos, BlockState, ? extends AbstractSimpleMachineBlockEntity> factory;

    private final VoxelShape shape;

    public SimpleMachineBlock(Properties properties, VoxelShape shape,
                              BiFunction<BlockPos, BlockState, ? extends AbstractSimpleMachineBlockEntity> factory) {
        super(properties);
        this.factory = factory;
        this.shape = shape;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return factory.apply(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MenuProvider menuProvider && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new MenuProvider() {
                @Override
                public Component getDisplayName() {
                    return menuProvider.getDisplayName();
                }

                @Nullable
                @Override
                public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int windowId, net.minecraft.world.entity.player.Inventory playerInv, Player p) {
                    return ((AbstractSimpleMachineBlockEntity) be).createMenu(windowId, playerInv, p);
                }
            }, buf -> buf.writeBlockPos(pos));
            com.timewarp.timewarp.network.PlayerActionAnimation.play(serverPlayer,
                    com.timewarp.timewarp.network.PlayerActionAnimation.Action.MACHINE);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock()) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof AbstractSimpleMachineBlockEntity machine) {
                machine.dropContents(level, pos);
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
