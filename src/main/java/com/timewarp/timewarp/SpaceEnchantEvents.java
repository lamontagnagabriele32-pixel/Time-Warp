package com.timewarp.timewarp;

import com.timewarp.timewarp.init.TimeWarpEnchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Gestisce l'effetto dell'enchant "Space":
 *  Livello 1 → riduce la velocità di caduta (gravità ridotta)
 *  Livello 2 → planata + Jump Boost I
 *  Livello 3 → quasi-volo + Jump Boost II + nessun danno da caduta
 */
@Mod.EventBusSubscriber(modid = TimeWarp.MODID)
public class SpaceEnchantEvents {

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.player.level().isClientSide()) return;

        Player player = event.player;
        int spaceLevel = getSpaceLevel(player);
        if (spaceLevel <= 0) return;

        // Riduzione velocità di caduta quando il player è in aria e scende
        if (!player.onGround() && !player.isInWater() && !player.isInLava()
                && player.getDeltaMovement().y < 0) {

            double reduction = switch (spaceLevel) {
                case 1 -> 0.01;
                case 2 -> 0.02;
                default -> 0.03;
            };
            double maxFall = switch (spaceLevel) {
                case 1 -> -0.25;
                case 2 -> -0.18;
                default -> -0.12;
            };
            double newY = Math.min(player.getDeltaMovement().y + reduction, maxFall);
            player.setDeltaMovement(
                    player.getDeltaMovement().x,
                    newY,
                    player.getDeltaMovement().z
            );
        }

        // Jump Boost solo al livello 3, per evitare un volo troppo facile
        if (player.tickCount % 20 == 0 && spaceLevel >= 3) {
            player.addEffect(new MobEffectInstance(MobEffects.JUMP, 40, 0, false, false));
        }

        // Azzera danno da caduta solo al livello 3 e solo per cadute importanti
        if (spaceLevel >= 3) {
            if (player instanceof net.minecraft.server.level.ServerPlayer sp && sp.fallDistance > 4) {
                sp.fallDistance = 0;
            }
        }
    }

    private static int getSpaceLevel(Player player) {
        int max = 0;
        for (ItemStack armor : player.getInventory().armor) {
            if (armor.isEmpty()) continue;
            int lvl = EnchantmentHelper.getItemEnchantmentLevel(
                    TimeWarpEnchantments.SPACE.get(), armor);
            if (lvl > max) max = lvl;
        }
        return max;
    }
}
