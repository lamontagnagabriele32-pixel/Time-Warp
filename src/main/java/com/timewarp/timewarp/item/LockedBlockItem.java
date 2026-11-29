package com.timewarp.timewarp.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * A BlockItem that exists (can be crafted, held, put in an inventory, shown in the
 * creative tab) but cannot actually be placed as a block yet. Used for content whose
 * *logic* is fully implemented but whose *access* is intentionally staged for later —
 * right now that's the four Rune Cores: placing them in the world already drives the
 * complete Temporal Gate activation sequence (see TemporalGateCoreBlockEntity), but
 * the Temporal Chamber structure that is meant to be the only legitimate place to find
 * them (spec section 21-22, worldgen) does not exist yet. Until it does, a player who
 * crafted a Rune Core from the existing recipe could open the Gate anywhere, with no
 * chamber, no lore context, and no real progression — this class is what prevents that
 * without touching the recipe, the block, or the activation logic itself.
 * <p>
 * Swapping a locked item back to a plain {@link BlockItem} later (once the Chamber
 * ships and the Gate is meant to be reachable) is a one-line change at the registration
 * site — nothing else in the codebase needs to change.
 */
public class LockedBlockItem extends BlockItem {

    public LockedBlockItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        // Creative players may place it: needed to build or edit Temporal Chambers by hand.
        if (context.getPlayer() != null && context.getPlayer().getAbilities().instabuild) {
            return super.place(context);
        }
        // Fails on both sides: server rejects the placement outright (so nothing gets
        // synced that then has to be undone), client sees the same "nothing happened"
        // result rather than a block flickering in and out.
        return InteractionResult.FAIL;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("item.timewarp.locked.tooltip").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }
}
