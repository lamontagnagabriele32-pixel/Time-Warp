package com.timewarp.timewarp.blockentity;

import com.timewarp.timewarp.enchantment.SpaceEnchantmentEvents;
import com.timewarp.timewarp.init.TimeWarpBlockEntities;
import com.timewarp.timewarp.init.TimeWarpItems;
import com.timewarp.timewarp.init.TimeWarpMenus;
import com.timewarp.timewarp.menu.SimpleMachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/**
 * Input a piece of armor already carrying the Time Warp enchantment (levels 1-4) +
 * any one of the four Runes, get the same piece back with the enchantment one level
 * higher. This is the real, working version of the "empower the enchantment with
 * runes" idea — done with direct enchantment-map manipulation in Java rather than a
 * data-driven recipe (which can't express "add one to whatever level is already on
 * this specific item" at all).
 */
public class RuneAltarBlockEntity extends AbstractSimpleMachineBlockEntity {

    public RuneAltarBlockEntity(BlockPos pos, BlockState state) {
        super(TimeWarpBlockEntities.RUNE_ALTAR.get(), pos, state);
    }

    private static boolean isAnyRune(ItemStack stack) {
        return stack.is(TimeWarpItems.RUNE_STABILITY.get())
                || stack.is(TimeWarpItems.RUNE_FLOW.get())
                || stack.is(TimeWarpItems.RUNE_ECHO.get())
                || stack.is(TimeWarpItems.RUNE_CONVERGENCE.get());
    }

    private static boolean canUpgrade(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.ArmorItem
                || stack.is(net.minecraft.world.item.Items.ENCHANTED_BOOK);
    }

    @Override
    protected ItemStack computeResult(ItemStack input, ItemStack material) {
        if (!canUpgrade(input) || !isAnyRune(material)) return ItemStack.EMPTY;

        Enchantment timeWarp = SpaceEnchantmentEvents.getTimeWarpEnchantment();
        if (timeWarp == null) return ItemStack.EMPTY;

        // getEnchantments() reads StoredEnchantments for enchanted books and the normal
        // Enchantments tag for gear; getItemEnchantmentLevel() ignores books entirely,
        // which made every book upgrade silently fail.
        ItemStack result = input.copy();
        result.setCount(1);
        Map<Enchantment, Integer> enchants = new HashMap<>(EnchantmentHelper.getEnchantments(result));
        int currentLevel = enchants.getOrDefault(timeWarp, 0);
        if (currentLevel <= 0 || currentLevel >= timeWarp.getMaxLevel()) {
            return ItemStack.EMPTY; // not enchanted with it yet, or already maxed
        }
        enchants.put(timeWarp, currentLevel + 1);
        EnchantmentHelper.setEnchantments(enchants, result);
        return result;
    }

    @Override
    public String describeFailure(ItemStack input, ItemStack material) {
        if (input.isEmpty() || material.isEmpty()) return null;
        if (!canUpgrade(input)) return "gui.timewarp.altar.need_armor";
        if (!isAnyRune(material)) return "gui.timewarp.altar.need_rune";
        Enchantment timeWarp = SpaceEnchantmentEvents.getTimeWarpEnchantment();
        if (timeWarp == null) return "gui.timewarp.altar.no_enchant_registered";
        int level = EnchantmentHelper.getEnchantments(input).getOrDefault(timeWarp, 0);
        if (level <= 0) return "gui.timewarp.altar.need_timewarp";
        if (level >= timeWarp.getMaxLevel()) return "gui.timewarp.altar.maxed";
        return null;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInv, Player player) {
        return new SimpleMachineMenu(TimeWarpMenus.RUNE_ALTAR.get(), windowId, playerInv, this);
    }
}
