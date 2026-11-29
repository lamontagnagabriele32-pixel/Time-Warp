package com.timewarp.timewarp.enchantment;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlot.Type;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import com.timewarp.timewarp.TimeWarpConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

public class TimeWarpEnchantmentType extends Enchantment {

    public TimeWarpEnchantmentType() {
        // Avoid accessing config values during early registry initialization (Forge loads config later).
        super(Rarity.VERY_RARE, EnchantmentCategory.ARMOR, new EquipmentSlot[]{
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
        });
    }

    private static int safeMinCost() {
        try {
            return TimeWarpConfig.ENCHANT_MIN_COST.get();
        } catch (IllegalStateException e) {
            return 50;
        }
    }

    private static int safeMaxCost() {
        try {
            return TimeWarpConfig.ENCHANT_MAX_COST.get();
        } catch (IllegalStateException e) {
            return 100;
        }
    }

    @Override
    public Rarity getRarity() {
        return TimeWarpConfig.GENERAL_SPEC.isLoaded() ? TimeWarpConfig.ENCHANT_RARITY.get() : super.getRarity();
    }

    @Override
    public int getMaxLevel() {
        return 5;
    }

    @Override
    public boolean isTreasureOnly() {
        // Allow obtaining via enchanting table and books.
        return false;
    }

    @Override
    public boolean isAllowedOnBooks() {
        return true;
    }

    @Override
    public int getMinCost(int level) {
        // use config values where available; fallback when config isn't loaded yet
        return safeMinCost();
    }

    @Override
    public int getMaxCost(int level) {
        return safeMaxCost();
    }

    @Override
    public boolean canEnchant(ItemStack stack) {
        // Allow the enchant on any armor piece. Boosts apply only when the full set is Scarlet.
        return stack.getItem() instanceof ArmorItem;
    }

    @Override
    public Component getFullname(int level) {
        // Convert level to Roman numerals
        String romanLevel = toRoman(level);
        
        // Main enchantment name with level
        MutableComponent name = Component.translatable(this.getDescriptionId()).append(" ").append(Component.literal(romanLevel));
        
        // Add tooltip description
        MutableComponent tip = Component.translatable(this.getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY);
        
        if (level >= 1 && level <= getMaxLevel()) {
            name.append("\n").append(tip).append("\n").append(Component.translatable(
                    getDescriptionId() + ".level." + level).withStyle(ChatFormatting.AQUA));
        } else {
            name.append("\n").append(tip);
        }
        return name;
    }

    private String toRoman(int num) {
        return switch (num) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(num);
        };
    }
}
