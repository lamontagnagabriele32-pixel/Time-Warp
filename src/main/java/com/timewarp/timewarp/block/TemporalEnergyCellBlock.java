package com.timewarp.timewarp.block;

import com.timewarp.timewarp.blockentity.TemporalEnergyCellBlockEntity;
import com.timewarp.timewarp.init.TimeWarpBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The Temporal Energy Cell (spec section 11): a portable/placeable battery for the
 * mod's Forge-energy (FE) system, storing power produced or consumed elsewhere (the
 * Temporal Forge already has its own internal buffer — this is the standalone storage
 * block other machines can charge from or push into).
 * <p>
 * {@code CHARGED} is a plain blockstate boolean, the same pattern {@link RuneCoreBlock}
 * uses for its ACTIVE state: server-authoritative, auto-synced via ordinary block
 * update packets, no manual networking needed just to make the light level and model
 * swap (temporal_energy_cell.png / temporal_energy_cell_active.png) react instantly
 * for every nearby client. It only tracks "has charge at all", not the exact amount —
 * the exact stored energy is real BlockEntity state (see
 * {@link TemporalEnergyCellBlockEntity}), it just isn't worth a numeric blockstate
 * property (16+ light levels would need 16+ block variants for no real visual gain).
 */
public class TemporalEnergyCellBlock extends BaseEntityBlock {

    public static final BooleanProperty CHARGED = BooleanProperty.create("charged");

    public TemporalEnergyCellBlock() {
        super(Properties.of()
                .mapColor(MapColor.COLOR_CYAN)
                .strength(4.0f, 1200.0f)
                .requiresCorrectToolForDrops().noOcclusion()
                .lightLevel(state -> state.getValue(CHARGED) ? 9 : 2));
        registerDefaultState(getStateDefinition().any().setValue(CHARGED, false));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return RelicShapes.TEMPORAL_ENERGY_CELL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(CHARGED);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TemporalEnergyCellBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, TimeWarpBlockEntities.TEMPORAL_ENERGY_CELL.get(), TemporalEnergyCellBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        if (level.getBlockEntity(pos) instanceof TemporalEnergyCellBlockEntity cell) {
            // Refuel: right-click with Temporalite converts one piece into FE. Only consumed
            // if the cell has room for the whole amount, so no energy is silently wasted.
            ItemStack held = player.getItemInHand(hand);
            if (held.is(com.timewarp.timewarp.init.TimeWarpItems.TEMPORALITE.get())) {
                int room = cell.getMaxEnergyStored() - cell.getEnergyStored();
                if (room >= TemporalEnergyCellBlockEntity.FE_PER_TEMPORALITE) {
                    cell.insertDirect(TemporalEnergyCellBlockEntity.FE_PER_TEMPORALITE);
                    if (!player.getAbilities().instabuild) held.shrink(1);
                    level.playSound(null, pos, com.timewarp.timewarp.init.TimeWarpSounds.GATE_POWER.get(),
                            net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 1.6f);
                } else {
                    player.displayClientMessage(Component.translatable("block.timewarp.temporal_energy_cell.full"), true);
                    return InteractionResult.CONSUME;
                }
            }
            player.displayClientMessage(Component.translatable("block.timewarp.temporal_energy_cell.status",
                    cell.getEnergyStored(), cell.getMaxEnergyStored()), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock()) {
            // Battery contents aren't a craftable/droppable item resource -- energy is
            // simply lost on removal, same as breaking a vanilla-style FE battery block
            // in most tech mods. Only the BlockEntity's capability provider needs
            // invalidating so nothing keeps a stale reference to it.
            if (level.getBlockEntity(pos) instanceof TemporalEnergyCellBlockEntity cell) {
                cell.invalidateCapability();
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
