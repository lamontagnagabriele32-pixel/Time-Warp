package com.timewarp.timewarp.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * One of the seven Memory Crystals. Non-stackable narrative items; right-clicking opens
 * a client-only playback screen (see client.screen.MemoryCrystalScreen) that plays the
 * crystal's real recorded audio and reveals its subtitles progressively. Deliberately has
 * no server-side effect or synced state — it's a personal lore-reading experience, not
 * something that needs to be server-authoritative, so no networking round-trip is involved.
 */
public class MemoryCrystalItem extends Item {
    private static final int[] PLAYBACK_TICKS = {0, 433, 463, 474, 510, 717, 356, 644};

    private final int recordingId;

    public MemoryCrystalItem(int recordingId) {
        super(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC));
        this.recordingId = recordingId;
    }

    public int getRecordingId() {
        return recordingId;
    }

    public static int playbackTicks(int recordingId) {
        return PLAYBACK_TICKS[recordingId];
    }

    @Override
    public InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level level, Player player, InteractionHand hand) {
        net.minecraft.world.item.ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.timewarp.timewarp.client.screen.MemoryCrystalScreenOpener.open(recordingId, stack.copy()));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
