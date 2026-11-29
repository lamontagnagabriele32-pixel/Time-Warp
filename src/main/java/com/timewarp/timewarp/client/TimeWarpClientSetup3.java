package com.timewarp.timewarp.client;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.client.particle.TemporalGenericParticle;
import com.timewarp.timewarp.client.renderer.TemporalGateRenderer;
import com.timewarp.timewarp.client.screen.AncientCacheScreen;
import com.timewarp.timewarp.client.screen.SimpleMachineScreen;
import com.timewarp.timewarp.client.screen.TemporalForgeScreen;
import com.timewarp.timewarp.menu.SimpleMachineMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.timewarp.timewarp.init.TimeWarpBlockEntities;
import com.timewarp.timewarp.init.TimeWarpMenus;
import com.timewarp.timewarp.init.TimeWarpParticles;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client-only registration for the 3.0.0 Temporal Technology update: the
 * Temporal Forge's screen and the three temporal particle providers. Named
 * "...3" to avoid clashing with any pre-existing client setup class while
 * keeping the diff for this update isolated and easy to review.
 */
@Mod.EventBusSubscriber(modid = TimeWarp.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class TimeWarpClientSetup3 {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(TimeWarpMenus.ANCIENT_CACHE.get(), AncientCacheScreen::new);
            MenuScreens.register(TimeWarpMenus.TEMPORAL_FORGE.get(), TemporalForgeScreen::new);
            MenuScreens.<SimpleMachineMenu, SimpleMachineScreen>register(TimeWarpMenus.RUNE_RESEARCH_TABLE.get(),
                    (SimpleMachineMenu m, Inventory inv, Component t) -> new SimpleMachineScreen(m, inv, t, "rune_research_table"));
            MenuScreens.<SimpleMachineMenu, SimpleMachineScreen>register(TimeWarpMenus.CRYSTAL_RESONATOR.get(),
                    (SimpleMachineMenu m, Inventory inv, Component t) -> new SimpleMachineScreen(m, inv, t, "crystal_resonator"));
            MenuScreens.<SimpleMachineMenu, SimpleMachineScreen>register(TimeWarpMenus.ANCIENT_RESEARCH_DEVICE.get(),
                    (SimpleMachineMenu m, Inventory inv, Component t) -> new SimpleMachineScreen(m, inv, t, "ancient_research_device"));
            MenuScreens.<SimpleMachineMenu, SimpleMachineScreen>register(TimeWarpMenus.RUNE_ALTAR.get(),
                    (SimpleMachineMenu m, Inventory inv, Component t) -> new SimpleMachineScreen(m, inv, t, "rune_altar"));
        });
    }

    @SubscribeEvent
    public static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(TimeWarpParticles.TEMPORAL_PARTICLE.get(),
                sprites -> new TemporalGenericParticle.ParticleProviderImpl(sprites, TemporalGenericParticle.Kind.PARTICLE));
        event.registerSpriteSet(TimeWarpParticles.TEMPORAL_SPARK.get(),
                sprites -> new TemporalGenericParticle.ParticleProviderImpl(sprites, TemporalGenericParticle.Kind.SPARK));
        event.registerSpriteSet(TimeWarpParticles.TEMPORAL_FRAGMENT.get(),
                sprites -> new TemporalGenericParticle.ParticleProviderImpl(sprites, TemporalGenericParticle.Kind.FRAGMENT));
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(TimeWarpBlockEntities.TEMPORAL_GATE.get(), TemporalGateRenderer::new);
        event.registerBlockEntityRenderer(TimeWarpBlockEntities.TEMPORAL_FORGE.get(),
                com.timewarp.timewarp.client.renderer.TemporalForgeRenderer::new);
    }
}
