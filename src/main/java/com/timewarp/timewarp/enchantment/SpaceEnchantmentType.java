package com.timewarp.timewarp.enchantment;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import com.timewarp.timewarp.TimeWarpConfig;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

public class SpaceEnchantmentType extends Enchantment {

    public SpaceEnchantmentType() {
        super(Rarity.VERY_RARE, EnchantmentCategory.ARMOR_CHEST, new EquipmentSlot[]{
                EquipmentSlot.HEAD,
                EquipmentSlot.CHEST,
                EquipmentSlot.LEGS,
                EquipmentSlot.FEET
        });
    }

    @Override
    public Rarity getRarity() {
        return TimeWarpConfig.GENERAL_SPEC.isLoaded() ? TimeWarpConfig.SPACE_ENCHANT_RARITY.get() : super.getRarity();
    }

    @Override
    public int getMaxLevel() {
        return 2;
    }

    @Override
    public int getMinCost(int level) {
        return 30 + (level - 1) * 15;
    }

    @Override
    public int getMaxCost(int level) {
        return getMinCost(level) + 40;
    }

    @Override
    public boolean isTreasureOnly() {
        return false;
    }

    @Override
    public boolean isAllowedOnBooks() {
        return true;
    }

    @Override
    public boolean canEnchant(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem;
    }

    @Override
    public boolean checkCompatibility(Enchantment other) {
        if (other instanceof SpaceEnchantmentType) return false;
        return super.checkCompatibility(other);
    }

    // FIX DEFINITIVO PER I NUMERI ROMANI (Space I / Space II) + TOOLTIP A CAPO
    @Override
    public Component getFullname(int level) {
        // Prende il nome tradotto nel file JSON ("Spazio" o "Space")
        MutableComponent name = Component.translatable(this.getDescriptionId());

        // Attacca il numero romano nativo di Minecraft (I, II)
        if (level != 1 || this.getMaxLevel() != 1) {
            name.append(" ").append(Component.translatable("enchantment.level." + level));
        }
        name.withStyle(ChatFormatting.AQUA);

        // Va a capo e mostra la descrizione
        MutableComponent tip = Component.translatable(this.getDescriptionId() + ".tooltip")
                .withStyle(ChatFormatting.GRAY);

        return name.append("\n").append(tip);
    }
}