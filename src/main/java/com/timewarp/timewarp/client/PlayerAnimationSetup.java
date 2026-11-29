package com.timewarp.timewarp.client;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.network.PlayerActionAnimation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Optional client entry point with no static references to third-party types. */
@Mod.EventBusSubscriber(modid = TimeWarp.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PlayerAnimationSetup {
    private PlayerAnimationSetup() {}

    public static boolean available() {
        return ModList.get().isLoaded("playeranimator");
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (available()) event.enqueueWork(PlayerAnimatorBridge::register);
    }

    public static void receive(PlayerActionAnimation packet) {
        var level = Minecraft.getInstance().level;
        if (!available() || level == null || !(level.getEntity(packet.actor()) instanceof AbstractClientPlayer player)
                || !player.getUUID().equals(packet.player())) return;
        PlayerAnimatorBridge.apply(player, packet);
    }
}
