package com.timewarp.timewarp.client;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.network.PlayerActionAnimation;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

/** Typed integration loaded only by the optional client entry point. */
final class PlayerAnimatorBridge {
    private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "actions");

    private PlayerAnimatorBridge() {}

    static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1250, player -> new ActionLayer());
        TimeWarp.LOGGER.info("[TimeWarp] Player Animator layer registered");
    }

    static void apply(AbstractClientPlayer player, PlayerActionAnimation packet) {
        if (!(PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER) instanceof ActionLayer layer)) return;
        if (packet.stop()) {
            if (layer.action == packet.action()) {
                layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), null);
                layer.action = null;
            }
            return;
        }
        var clip = PlayerAnimationRegistry.getAnimation(packet.action().clip);
        if (clip == null) {
            TimeWarp.LOGGER.warn("[TimeWarp] Player Animator clip missing: {}", packet.action().clip);
            return;
        }
        if (packet.elapsed() >= clip.endTick) return;
        layer.action = packet.action();
        var animation = new KeyframeAnimationPlayer(clip, packet.elapsed()).setFirstPersonMode(FirstPersonMode.VANILLA);
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(3, Ease.INOUTSINE), animation);
        TimeWarp.LOGGER.debug("[TimeWarp] Played {} for {} at tick {}", packet.action().clip,
                player.getGameProfile().getName(), packet.elapsed());
    }

    private static final class ActionLayer extends ModifierLayer<IAnimation> {
        private PlayerActionAnimation.Action action;
    }
}
