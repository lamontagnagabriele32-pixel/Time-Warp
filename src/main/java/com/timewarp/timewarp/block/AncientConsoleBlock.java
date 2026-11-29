package com.timewarp.timewarp.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Compact carved equipment with a footprint matching its solid model elements. */
public class AncientConsoleBlock extends HorizontalRelicBlock {
    public AncientConsoleBlock(VoxelShape northShape) {
        this(northShape, consoleProperties().lightLevel(state -> 6));
    }

    protected AncientConsoleBlock(VoxelShape northShape, Properties properties) {
        super(properties, northShape);
    }

    protected static Properties consoleProperties() {
        return Properties.of().mapColor(MapColor.COLOR_CYAN).strength(4.0f, 1200.0f)
                .requiresCorrectToolForDrops().noOcclusion();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("block.timewarp.ancient_console.flavor"), true);
            com.timewarp.timewarp.network.PlayerActionAnimation.play(player,
                    com.timewarp.timewarp.network.PlayerActionAnimation.Action.INSPECT);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
