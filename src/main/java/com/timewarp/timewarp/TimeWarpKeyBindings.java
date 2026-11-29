package com.timewarp.timewarp;

import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent; // IMPORT FIXATO
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = TimeWarp.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class TimeWarpKeyBindings {
    public static final KeyMapping RECALL = new KeyMapping(
        "key.timewarp.recall", // Traduzione in lang
        GLFW.GLFW_KEY_J, // Tasto J
        "key.categories.timewarp" // Categoria
    );
    public static final KeyMapping AREA_ABILITY = new KeyMapping(
        "key.timewarp.area_ability", // Traduzione in lang
        GLFW.GLFW_KEY_Z, // Tasto Z
        "key.categories.timewarp" // Categoria
    );
    @SubscribeEvent
    public static void registerKeyBindings(RegisterKeyMappingsEvent event) {
        event.register(RECALL);
        event.register(AREA_ABILITY);
    }
}
