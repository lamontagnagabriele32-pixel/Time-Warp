package com.timewarp.timewarp.init;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.enchantment.TimeWarpEnchantmentType;
import com.timewarp.timewarp.enchantment.SpaceEnchantmentType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class TimeWarpEnchantments {
    public static final DeferredRegister<Enchantment> ENCHANTMENTS =
            DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, TimeWarp.MODID);

    /** Incantesimo Time Warp: armatura incantata → rewind automatico alla morte */
    public static final RegistryObject<Enchantment> TIME_WARP =
            ENCHANTMENTS.register("time_warp", TimeWarpEnchantmentType::new);

    /** Incantesimo Space: armatura incantata → planata / riduzione caduta + salto bonus */
    public static final RegistryObject<Enchantment> SPACE =
            ENCHANTMENTS.register("space", SpaceEnchantmentType::new);
}
