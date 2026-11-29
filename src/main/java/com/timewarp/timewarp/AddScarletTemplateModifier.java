package com.timewarp.timewarp;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import com.timewarp.timewarp.init.TimeWarpItems;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

public class AddScarletTemplateModifier extends LootModifier {

    public static final Codec<AddScarletTemplateModifier> CODEC = RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, AddScarletTemplateModifier::new));

    protected AddScarletTemplateModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        // 15% chance to add scarlet template
        if (context.getRandom().nextFloat() < 0.15f) {
            ItemStack template = new ItemStack(TimeWarpItems.SCARLET_TEMPLATE.get());
            generatedLoot.add(template);
        }
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
