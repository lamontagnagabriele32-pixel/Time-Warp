package com.timewarp.timewarp.block;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.blockentity.GateActivationState;
import com.timewarp.timewarp.blockentity.TemporalGateBlockEntity;
import com.timewarp.timewarp.init.TimeWarpBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The Temporal Fracture. Deliberately NOT a Nether-Portal lookalike: no baked model
 * or texture at all — {@link #getRenderShape} returns INVISIBLE and the actual
 * "crack in reality" look is drawn procedurally in client.renderer.TemporalGateRenderer
 * (vertex-colored geometry, no PNG needed) plus ambient temporal_fragment particles.
 * <p>
 * Doubles as a two-way portal to the dedicated {@code timewarp:void} dimension (see
 * data/timewarp/dimension/void.json) — walking into it teleports the player there,
 * and walking into one that (very rarely) exists on the other side brings them back
 * to the Overworld. Uses vanilla's own portal-cooldown fields on Entity so repeated
 * ticks of overlap don't fire the teleport over and over.
 */
public class TemporalGateBlock extends BaseEntityBlock {

    private static final VoxelShape SHAPE = Shapes.box(0.2, 0.0, 0.2, 0.8, 1.0, 0.8);

    public static final ResourceKey<Level> VOID_DIMENSION = ResourceKey.create(
            Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "void"));

    public TemporalGateBlock() {
        super(Properties.of()
                .mapColor(MapColor.COLOR_CYAN)
                .noCollission()
                .noOcclusion()
                .strength(-1.0f, 3600000.0f) // unbreakable, like a portal
                .pushReaction(PushReaction.BLOCK)
                .lightLevel(state -> 12));
    }

    @Override
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!GateActivationState.GATE_OPENING_ENABLED || !(level instanceof ServerLevel serverLevel)) return;
        if (!(entity instanceof ServerPlayer player)) return;
        if (entity.isOnPortalCooldown()) return;

        ResourceKey<Level> targetDim = serverLevel.dimension() == VOID_DIMENSION ? Level.OVERWORLD : VOID_DIMENSION;
        ServerLevel targetLevel = serverLevel.getServer().getLevel(targetDim);
        if (targetLevel == null) return; // dimension failed to load — fail safe, don't strand the player

        int landingX = player.getBlockX();
        int landingZ = player.getBlockZ();
        int landingY = targetLevel.getHeight(Heightmap.Types.MOTION_BLOCKING, landingX, landingZ);

        player.teleportTo(targetLevel, landingX + 0.5, landingY + 1.0, landingZ + 0.5, player.getYRot(), player.getXRot());
        entity.setPortalCooldown();
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TemporalGateBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, TimeWarpBlockEntities.TEMPORAL_GATE.get(), TemporalGateBlockEntity::serverTick);
    }
}
