package com.timewarp.timewarp.client;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.TimeWarpKeyBindings;
import com.timewarp.timewarp.network.AreaAbilityPacket;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TimeWarp.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class TimeWarpKeyInputHandler {

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.screen != null)
            return;

        if (TimeWarpKeyBindings.RECALL.consumeClick()) {
            RecallAnimationHandler.requestRecall();
        }

        if (TimeWarpKeyBindings.AREA_ABILITY.consumeClick()) {
            TimeWarp.NETWORK.sendToServer(new AreaAbilityPacket());
        }
    }
}
