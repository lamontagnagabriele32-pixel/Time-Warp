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

    private static final UUID SPACE_JUMP_UUID = UUID.fromString("1a2b3c4d-5e6f-7a8b-9c0d-1e2f3a4b5c6d");
    private static final AttributeModifier SPACE_JUMP_MODIFIER = new AttributeModifier(SPACE_JUMP_UUID, "Space Enchantment Jump Boost", 0.25D, AttributeModifier.Operation.ADDITION);

    public static Enchantment getSpaceEnchantment() {
        ResourceLocation id = ResourceLocation.tryBuild(TimeWarp.MODID, "space");
        return id != null ? ForgeRegistries.ENCHANTMENTS.getValue(id) : null;
    }

    public static Enchantment getTimeWarpEnchantment() {
        ResourceLocation id = ResourceLocation.tryBuild(TimeWarp.MODID, "time_warp");
        return id != null ? ForgeRegistries.ENCHANTMENTS.getValue(id) : null;
    }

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

    @SubscribeEvent
    public static void onPlayerTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Player player) {
            Enchantment spaceEnchant = getSpaceEnchantment();

            if (spaceEnchant != null) {
                int spaceLevel = EnchantmentHelper.getEnchantmentLevel(spaceEnchant, player);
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

    public static boolean hasAnyRecallEnchantment(Player player) {
        // Recall now requires the Space enchantment specifically — Time Warp alone (armor-only,
        // rewind-focused) no longer grants it.
        Enchantment spaceEnchant = getSpaceEnchantment();
        int spaceLevel = spaceEnchant != null ? EnchantmentHelper.getEnchantmentLevel(spaceEnchant, player) : 0;
        return spaceLevel > 0;
    }
}