package com.timewarp.timewarp;

import com.timewarp.timewarp.init.TimeWarpItems;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * One-time migration for the Scarlet Blade -> Scarlet Sword rename.
 * <p>
 * "Scarlet Blade" ({@code timewarp:scarlet_blade}) and "Scarlet Sword"
 * ({@code timewarp:scarlet_sword}) are the exact same weapon -- identical tier,
 * damage, attack speed and texture (see {@link com.timewarp.timewarp.item.ScarletBladeItem}
 * vs the {@code SCARLET_SWORD} registration in {@code TimeWarpItems}) -- the item was
 * simply renamed. The old crafting recipe was removed so nobody can obtain a fresh
 * Scarlet Blade going forward, but any copy a player already had sitting in an
 * inventory before this update needs an active migration, not just a silent rename:
 * Minecraft does not auto-convert one registered item ID into another on load, it
 * would just keep being a (now dead-end, unobtainable) Scarlet Blade forever.
 * <p>
 * This class watches for that leftover item on login, swaps it 1:1 for a real Scarlet
 * Sword carrying over every enchantment/name/lore the old stack had, and hands the
 * player a short in-universe "sorry for the mix-up" book explaining the change -- once
 * per player, ever, tracked via the vanilla PlayerPersisted NBT tag so it survives
 * logout/login but never repeats.
 */
@Mod.EventBusSubscriber(modid = TimeWarp.MODID)
public class ScarletBladeMigrationEvents {

    private static final String MIGRATION_FLAG_KEY = "timewarp_scarlet_blade_migrated";

    // ===================================================================
    // Entry point
    // ===================================================================

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        // "PlayerPersisted" is the one sub-tag of an entity's persistent data that
        // Minecraft actually writes to the player file and reads back -- everything
        // else under getPersistentData() is transient and would make this run again
        // on every single login, book and all.
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(MIGRATION_FLAG_KEY)) {
            return; // this player has already been through the migration once
        }

        int convertedCount = migrateInventory(player);

        // Only bother the player with an apology book if they actually had the old
        // item -- no point handing everyone who never owned a Scarlet Blade a letter
        // about a change that never affected them.
        if (convertedCount > 0) {
            giveApologyBook(player);
            giveCraftingRefund(player, convertedCount);
        }

        persisted.putBoolean(MIGRATION_FLAG_KEY, true);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    // ===================================================================
    // Inventory scan + conversion
    // ===================================================================

    /**
     * Walks the player's main inventory, armor and offhand slots and swaps every
     * legacy Scarlet Blade stack found for an equivalent Scarlet Sword. Ender chest
     * contents are intentionally left untouched here -- most players keep gear either
     * on them or in the main inventory, and touching the ender chest would mean
     * loading a second, separate container just for this one-off pass.
     *
     * @return how many stacks were converted, used only to decide whether to hand out
     *         the apology book.
     */
    private static int migrateInventory(ServerPlayer player) {
        int converted = 0;
        converted += migrateSlotList(player.getInventory().items);
        converted += migrateSlotList(player.getInventory().armor);
        converted += migrateSlotList(player.getInventory().offhand);
        return converted;
    }

    private static int migrateSlotList(NonNullList<ItemStack> slots) {
        int converted = 0;
        for (int i = 0; i < slots.size(); i++) {
            ItemStack replacement = convertIfLegacyBlade(slots.get(i));
            if (replacement != null) {
                slots.set(i, replacement);
                converted++;
            }
        }
        return converted;
    }

    /**
     * Returns a Scarlet Sword stack carrying over the old stack's enchantments, custom
     * name, lore and count, or {@code null} if the given stack isn't a legacy Scarlet
     * Blade at all. A straight NBT copy is safe here specifically because the two
     * items share identical stats/tier -- nothing about the item's own behaviour
     * differs, only its identity and (as of this update) its name.
     */
    private static ItemStack convertIfLegacyBlade(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != TimeWarpItems.SCARLET_BLADE_LEGACY.get()) {
            return null;
        }

        ItemStack replacement = new ItemStack(TimeWarpItems.SCARLET_SWORD.get(), stack.getCount());
        if (stack.getTag() != null) {
            replacement.setTag(stack.getTag().copy());
        }
        return replacement;
    }

    // ===================================================================
    // Crafting cost refund
    // ===================================================================

    /**
     * Hands back the exact ingredients the old, now-removed {@code scarlet_blade.json}
     * recipe used to cost: 2x Scarlet Ingot, 3x Redstone Block, 1x Diamond, 1x Stick
     * (pattern was "IRI" / "RDR" / " S "). The new {@code scarlet_sword.json} recipe
     * is cheaper (2x Scarlet Ingot + 1x Stick), so simply swapping the item would leave
     * a player who originally paid the old, steeper price worse off than someone who
     * crafts it fresh today -- this closes that gap. Scaled by {@code count} so a
     * player who somehow had multiple legacy blades gets refunded for all of them, not
     * just one.
     */
    private static void giveCraftingRefund(ServerPlayer player, int count) {
        giveOrDrop(player, new ItemStack(TimeWarpItems.SCARLET_INGOT.get(), 2 * count));
        giveOrDrop(player, new ItemStack(Items.REDSTONE_BLOCK, 3 * count));
        giveOrDrop(player, new ItemStack(Items.DIAMOND, 1 * count));
        giveOrDrop(player, new ItemStack(Items.STICK, 1 * count));
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    // ===================================================================
    // Apology book
    // ===================================================================

    /**
     * Builds and delivers a two-page written book explaining the rename. Pages use
     * translatable components (not raw strings) so the book reads correctly in every
     * language the mod ships a lang file for, per spec section 37.
     */
    private static void giveApologyBook(ServerPlayer player) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);

        CompoundTag tag = new CompoundTag();
        tag.putString("title", Component.translatable("book.timewarp.scarlet_apology.title").getString());
        tag.putString("author", "Time Warp Team");
        tag.putInt("generation", 0);

        ListTag pages = new ListTag();
        pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable("book.timewarp.scarlet_apology.page1"))));
        pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable("book.timewarp.scarlet_apology.page2"))));
        tag.put("pages", pages);

        book.setTag(tag);

        giveOrDrop(player, book);
    }
}
