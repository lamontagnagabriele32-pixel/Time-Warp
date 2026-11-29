/*
package com.timewarp.timewarp.enchantment;

import com.timewarp.timewarp.TimeWarp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = TimeWarp.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SpaceEnchantmentEvents {

    // UUID univoco e modificatore per l'altezza del salto (Equivale a Jump Boost I)
    private static final UUID SPACE_JUMP_UUID = UUID.fromString("1a2b3c4d-5e6f-7a8b-9c0d-1e2f3a4b5c6d");
    private static final AttributeModifier SPACE_JUMP_MODIFIER = new AttributeModifier(SPACE_JUMP_UUID, "Space Enchantment Jump Boost", 0.25D, AttributeModifier.Operation.ADDITION);

    // Recupera l'incantesimo Space dal registro in modo sicuro per la 1.20.1
    public static Enchantment getSpaceEnchantment() {
        return ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(TimeWarp.MODID, "space"));
    }

    // REGOLA 1: Riduzione Danni da Caduta (Livello I: -4HP / Livello II: -8HP)
    @SubscribeEvent
    public static void onLivingFallDamage(LivingHurtEvent event) {
        if (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FALL)) {
            LivingEntity entity = event.getEntity();
            Enchantment spaceEnchant = getSpaceEnchantment();

            if (spaceEnchant != null) {
                int spaceLevel = EnchantmentHelper.getEnchantmentLevel(spaceEnchant, entity);

                if (spaceLevel == 1) {
                    float nuovoDanno = Math.max(event.getAmount() - 4.0F, 0.0F);
                    event.setAmount(nuovoDanno);
                    if (nuovoDanno <= 0.0F) event.setCanceled(true);
                }
                else if (spaceLevel >= 2) {
                    float nuovoDanno = Math.max(event.getAmount() - 8.0F, 0.0F);
                    event.setAmount(nuovoDanno);
                    if (nuovoDanno <= 0.0F) event.setCanceled(true);
                }
            }
        }
    }

    // REGOLA 2: Salto aumentato passivamente senza generare alcuna icona grafica o sfarfallio nell'HUD
    @SubscribeEvent
    public static void onPlayerTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Player player) {
            Enchantment spaceEnchant = getSpaceEnchantment();

            if (spaceEnchant != null) {
                int spaceLevel = EnchantmentHelper.getEnchantmentLevel(spaceEnchant, player);
                // CORREZIONE COMPILAZIONE: Usiamo Attributes.JUMP_STRENGTH di Minecraft vanilla, supportato nativamente
                AttributeInstance jumpStrength = player.getAttribute(Attributes.JUMP_STRENGTH);

                if (jumpStrength != null) {
                    if (spaceLevel >= 2) {
                        if (!jumpStrength.hasModifier(SPACE_JUMP_MODIFIER)) {
                            jumpStrength.addTransientModifier(SPACE_JUMP_MODIFIER);
                        }
                    } else {
                        if (jumpStrength.hasModifier(SPACE_JUMP_MODIFIER)) {
                            jumpStrength.removeModifier(SPACE_JUMP_MODIFIER);
                        }
                    }
                }
            }
        }
    }

    // Metodo di supporto da chiamare dentro il tuo pacchetto di rete del Recall lato Server
    public static boolean hasSpaceEnchantment(Player player) {
        Enchantment spaceEnchant = getSpaceEnchantment();
        if (spaceEnchant == null) return false;
        return EnchantmentHelper.getEnchantmentLevel(spaceEnchant, player) > 0;
    }
}

 */