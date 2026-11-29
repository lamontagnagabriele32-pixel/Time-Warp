package com.timewarp.timewarp;

import com.mojang.serialization.Codec;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class TimeWarpLootModifiers {
    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> GLM =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, TimeWarp.MODID);

    public static final RegistryObject<Codec<AddTimeWarpBookModifier>> ADD_BOOK =
            GLM.register("add_time_warp_book", () -> AddTimeWarpBookModifier.CODEC);

    public static final RegistryObject<Codec<AddScarletShardModifier>> ADD_SHARD =
            GLM.register("add_scarlet_shard", () -> AddScarletShardModifier.CODEC);

    public static final RegistryObject<Codec<AddScarletTemplateModifier>> ADD_TEMPLATE =
            GLM.register("add_scarlet_template", () -> AddScarletTemplateModifier.CODEC);

}
