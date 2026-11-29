package com.timewarp.timewarp;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import com.timewarp.timewarp.init.TimeWarpItems;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class AddScarletShardModifier extends LootModifier {

    public static final Codec<AddScarletShardModifier> CODEC = RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, AddScarletShardModifier::new));

    protected AddScarletShardModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (context.getRandom().nextFloat() < 0.1f) {
            generatedLoot.add(new ItemStack(TimeWarpItems.SCARLET_INGOT.get()));
        }
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
