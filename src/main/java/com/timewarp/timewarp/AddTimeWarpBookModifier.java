package com.timewarp.timewarp;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import com.timewarp.timewarp.init.TimeWarpEnchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

public class AddTimeWarpBookModifier extends LootModifier {

    public static final Codec<AddTimeWarpBookModifier> CODEC = RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, AddTimeWarpBookModifier::new));

    protected AddTimeWarpBookModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        // Only generate the Time Warp enchanted book from loot if explicitly enabled in config.
        double chance = TimeWarpConfig.ENCHANT_BOOK_LOOT_CHANCE.get();
        if (chance <= 0.0D) {
            return generatedLoot;
        }
        if (context.getRandom().nextFloat() < chance) {
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            EnchantmentHelper.setEnchantments(
                    java.util.Map.of(TimeWarpEnchantments.TIME_WARP.get(), 1), book);
            generatedLoot.add(book);
        }
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
