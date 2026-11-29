package com.timewarp.timewarp.init;

import com.timewarp.timewarp.TimeWarp;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Custom armor material used by Time Warp armor.
 */
public class TimeWarpArmorMaterials implements ArmorMaterial {
    public static final ArmorMaterial CHRONO = new TimeWarpArmorMaterials();
    public static final ArmorMaterial VOIDSCARLET = new VoidscarletArmorMaterial();
    public static final ArmorMaterial TEMPORALITE = new TemporaliteArmorMaterial();

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        // Minecraft uses specific base values per armor slot.
        int base = switch (type) {
            case BOOTS -> 13;
            case LEGGINGS -> 15;
            case CHESTPLATE -> 16;
            case HELMET -> 11;
        };
        return base * 25;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> 4;
            case CHESTPLATE -> 8;
            case LEGGINGS -> 7;
            case BOOTS -> 4;
        };
    }

    @Override
    public int getEnchantmentValue() {
        return 30;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_NETHERITE;
    }

    @Override
    public Ingredient getRepairIngredient() {
        TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "scarlet_ingot"));
        return Ingredient.of(tag);
    }

    @Override
    public String getName() {
        return TimeWarp.MODID + ":scarlet_robe";
    }

    @Override
    public float getToughness() {
        return 5.0F;
    }

    @Override
    public float getKnockbackResistance() {
        return 0.3F;
    }
    
    // Voidscarlet armor material - upgraded version of Scarlet
    private static class VoidscarletArmorMaterial implements ArmorMaterial {
        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            int base = switch (type) {
                case BOOTS -> 13;
                case LEGGINGS -> 15;
                case CHESTPLATE -> 16;
                case HELMET -> 11;
            };
            return base * 30; // Increased durability
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return switch (type) {
                case HELMET -> 5;  // Increased from 4
                case CHESTPLATE -> 9;  // Increased from 8
                case LEGGINGS -> 8;  // Increased from 7
                case BOOTS -> 5;  // Increased from 4
            };
        }

        @Override
        public int getEnchantmentValue() {
            return 35; // Increased from 30
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_NETHERITE;
        }

        @Override
        public Ingredient getRepairIngredient() {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "voidforged_ingot"));
            return Ingredient.of(tag);
        }

        @Override
        public String getName() {
            return TimeWarp.MODID + ":void_robe";
        }

        @Override
        public float getToughness() {
            return 6.0F; // Increased from 5.0F
        }

        @Override
        public float getKnockbackResistance() {
            return 0.4F; // Increased from 0.3F
        }
    }

    // Temporalite armor material - the ancient civilization's own armor, superior to Voidscarlet
    private static class TemporaliteArmorMaterial implements ArmorMaterial {
        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            int base = switch (type) {
                case BOOTS -> 13;
                case LEGGINGS -> 15;
                case CHESTPLATE -> 16;
                case HELMET -> 11;
            };
            return base * 35; // Voidscarlet is *30
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return switch (type) {
                case HELMET -> 6;      // Voidscarlet is 5
                case CHESTPLATE -> 10; // Voidscarlet is 9
                case LEGGINGS -> 9;    // Voidscarlet is 8
                case BOOTS -> 6;       // Voidscarlet is 5
            };
        }

        @Override
        public int getEnchantmentValue() {
            return 40; // Voidscarlet is 35
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_NETHERITE;
        }

        @Override
        public Ingredient getRepairIngredient() {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "temporalite"));
            return Ingredient.of(tag);
        }

        @Override
        public String getName() {
            return TimeWarp.MODID + ":temporalite";
        }

        @Override
        public float getToughness() {
            return 7.0F; // Voidscarlet is 6.0F
        }

        @Override
        public float getKnockbackResistance() {
            return 0.5F; // Voidscarlet is 0.4F
        }
    }
    
    // Scarlet tool tier - superior to netherite
    public static final Tier SCARLET_TIER = new Tier() {
        @Override
        public int getUses() {
            return 2200; // Netherite is 2031
        }
        
        @Override
        public float getSpeed() {
            return 9.5F; // Netherite is 9.0F
        }
        
        @Override
        public float getAttackDamageBonus() {
            return 4.5F; // Netherite is 4.0F
        }
        
        @Override
        public int getLevel() {
            return 4; // Netherite is 4
        }
        
        @Override
        public int getEnchantmentValue() {
            return 18; // Netherite is 15
        }
        
        @Override
        public net.minecraft.world.item.crafting.Ingredient getRepairIngredient() {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "scarlet_ingot"));
            return Ingredient.of(tag);
        }
    };
    
    // Void tool tier - superior to Scarlet
    public static final Tier VOID_TIER = new Tier() {
        @Override
        public int getUses() {
            return 2800; // Scarlet is 2200
        }
        
        @Override
        public float getSpeed() {
            return 10.5F; // Scarlet is 9.5F
        }
        
        @Override
        public float getAttackDamageBonus() {
            return 5.5F; // Scarlet is 4.5F
        }
        
        @Override
        public int getLevel() {
            return 5; // Scarlet is 4
        }
        
        @Override
        public int getEnchantmentValue() {
            return 22; // Scarlet is 18
        }
        
        @Override
        public net.minecraft.world.item.crafting.Ingredient getRepairIngredient() {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "voidforged_ingot"));
            return Ingredient.of(tag);
        }
    };

    // Temporalite tool tier - the ancient civilization's material, superior to Void
    public static final Tier TEMPORALITE_TIER = new Tier() {
        @Override
        public int getUses() {
            return 3200; // Void is 2800
        }

        @Override
        public float getSpeed() {
            return 11.5F; // Void is 10.5F
        }

        @Override
        public float getAttackDamageBonus() {
            return 6.0F; // Void is 5.5F
        }

        @Override
        public int getLevel() {
            return 6; // Void is 5
        }

        @Override
        public int getEnchantmentValue() {
            return 26; // Void is 22
        }

        @Override
        public net.minecraft.world.item.crafting.Ingredient getRepairIngredient() {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "temporalite"));
            return Ingredient.of(tag);
        }
    };
}
