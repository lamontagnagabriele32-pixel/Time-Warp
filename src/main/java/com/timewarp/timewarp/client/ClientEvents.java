package com.timewarp.timewarp.client;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.init.TimeWarpEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TimeWarp.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientEvents {

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null)
            return;

        if (!mc.player.hasEffect(TimeWarpEffects.NOSTALGIA_BLIND.get()))
            return;

        GuiGraphics gui = event.getGuiGraphics();
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        gui.fill(0, 0, width, height, 0xCCFF6600);
        for (int y = 0; y < height; y += 20) {
            int alpha = 60 + ((y / 20) % 2) * 80;
            gui.fill(0, y, width, y + 10, (alpha << 24) | 0x00FF88);
        }
        gui.fill(0, 0, width, height, 0x55FF0000);
    }

    @SubscribeEvent
    public static void onRenderStatusIcons(RenderGuiOverlayEvent.Post event) {
        // RenderGuiOverlayEvent fires once per vanilla overlay layer; filter to a single one
        // (right after the hotbar draws) so this only runs once per frame, not a dozen times.
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        TimeWarpStatusIcons.render(event.getGuiGraphics(), width, height, event.getPartialTick());
    }
}

