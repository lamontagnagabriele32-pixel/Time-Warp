package com.timewarp.timewarp.init;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.effect.NostalgiaBlindEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class TimeWarpEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, TimeWarp.MODID);

    public static final RegistryObject<MobEffect> NOSTALGIA_BLIND = EFFECTS.register("nostalgia_blind", NostalgiaBlindEffect::new);
}