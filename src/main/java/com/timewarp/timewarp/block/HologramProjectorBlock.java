package com.timewarp.timewarp.block;

import com.timewarp.timewarp.item.MemoryCrystalItem;
import com.timewarp.timewarp.init.TimeWarpParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * The Ancient Hologram Projector: the one console that actually does something.
 * <ul>
 *   <li>Right-click with a Memory Crystal: the memory is archived (unlocked, stored on
 *       the player so it survives death) and played back on the client.</li>
 *   <li>Right-click with anything else: a short lore fragment. The more memories the
 *       player has archived, the deeper the fragments they can hear.</li>
 * </ul>
 * Unlock state is a bitmask in the player's persisted data (bit n-1 = crystal n);
 * nothing needs to be synced, since the only reader is this block.
 */
public class HologramProjectorBlock extends AncientConsoleBlock {

    private static final int LORE_LINES = 7;
    private static final String KEY = "TimeWarpMemories";
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public HologramProjectorBlock() {
        super(RelicShapes.HOLOGRAM_PROJECTOR, consoleProperties().lightLevel(state -> state.getValue(ACTIVE) ? 9 : 3));
        registerDefaultState(defaultBlockState().setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ACTIVE);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(ACTIVE)) level.setBlock(pos, state.setValue(ACTIVE, false), Block.UPDATE_CLIENTS);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(ACTIVE) && random.nextInt(4) == 0) {
            level.addParticle(TimeWarpParticles.TEMPORAL_PARTICLE.get(), pos.getX() + 0.5,
                    pos.getY() + 0.72, pos.getZ() + 0.5, 0, 0.015, 0);
        }
    }

    // -----------------------------------------------------------------
    // Persistence helpers (server side)
    // -----------------------------------------------------------------

    private static CompoundTag persisted(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static int getUnlockedMask(Player player) {
        return persisted(player).getInt(KEY);
    }

    private static int countBits(int mask) {
        return Integer.bitCount(mask & 0x7F);
    }

    // -----------------------------------------------------------------
    // Interaction
    // -----------------------------------------------------------------

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);

        // --- Memory Crystal: archive + play back --------------------------------------
        if (held.getItem() instanceof MemoryCrystalItem crystal) {
            if (level.isClientSide) {
                // Same client-only playback screen the item itself opens.
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        com.timewarp.timewarp.client.screen.MemoryCrystalScreenOpener.open(
                                crystal.getRecordingId(), held.copy()));
                return InteractionResult.SUCCESS;
            }
            if (!state.getValue(ACTIVE)) {
                level.setBlock(pos, state.setValue(ACTIVE, true), Block.UPDATE_CLIENTS);
                level.scheduleTick(pos, this, MemoryCrystalItem.playbackTicks(crystal.getRecordingId()));
            }
            com.timewarp.timewarp.network.PlayerActionAnimation.play(player,
                    com.timewarp.timewarp.network.PlayerActionAnimation.Action.PROJECTOR);
            int bit = 1 << (crystal.getRecordingId() - 1);
            CompoundTag tag = persisted(player);
            int mask = tag.getInt(KEY);
            if ((mask & bit) == 0) {
                tag.putInt(KEY, mask | bit);
                player.displayClientMessage(Component.translatable(
                        "block.timewarp.hologram.archived", crystal.getRecordingId(), countBits(mask | bit)), true);
            } else {
                player.displayClientMessage(Component.translatable("block.timewarp.hologram.replay"), true);
            }
            return InteractionResult.CONSUME;
        }

        // --- Anything else: a lore fragment -------------------------------------------
        if (level.isClientSide) return InteractionResult.SUCCESS;

        int unlocked = countBits(getUnlockedMask(player));
        // Fragments 1..(1+unlocked) are available; pick one at random, never beyond the cap.
        int available = Math.min(LORE_LINES, 1 + unlocked);
        int line = 1 + level.random.nextInt(available);
        player.displayClientMessage(Component.translatable("block.timewarp.hologram.lore." + line), false);
        com.timewarp.timewarp.network.PlayerActionAnimation.play(player,
                com.timewarp.timewarp.network.PlayerActionAnimation.Action.INSPECT);
        return InteractionResult.CONSUME;
    }
}
