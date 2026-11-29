package com.timewarp.timewarp;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;

@Mod.EventBusSubscriber(modid = TimeWarp.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class TimeWarpConfig {

    public static final ForgeConfigSpec GENERAL_SPEC;

    public static ForgeConfigSpec.IntValue REWIND_SECONDS;
    public static ForgeConfigSpec.IntValue COOLDOWN_MINUTES;
    public static ForgeConfigSpec.IntValue XP_COST;
    public static ForgeConfigSpec.IntValue DROP_REMOVE_RADIUS;

    public static ForgeConfigSpec.EnumValue<net.minecraft.world.item.enchantment.Enchantment.Rarity> ENCHANT_RARITY;
    public static ForgeConfigSpec.EnumValue<net.minecraft.world.item.enchantment.Enchantment.Rarity> SPACE_ENCHANT_RARITY;
    public static ForgeConfigSpec.IntValue ENCHANT_MIN_COST;
    public static ForgeConfigSpec.IntValue ENCHANT_MAX_COST;
    public static ForgeConfigSpec.DoubleValue ENCHANT_BOOK_LOOT_CHANCE;
    public static ForgeConfigSpec.BooleanValue ENCHANT_VILLAGER_TRADE_ENABLED;
    public static ForgeConfigSpec.IntValue ENCHANT_VILLAGER_EMERALD_COST;

    // Auto-seed spawn on server start
    public static ForgeConfigSpec.BooleanValue AUTO_SEED_SPAWN;
    public static ForgeConfigSpec.IntValue AUTO_SEED_RADIUS;
    public static ForgeConfigSpec.IntValue AUTO_SEED_SAMPLES;
    public static ForgeConfigSpec.DoubleValue AUTO_SEED_CHANCE;
    public static ForgeConfigSpec.BooleanValue AUTO_REPLACE_ON_CREATIVE_PLACE;
    // Apply replacement on any player block placement (not only creative)
    public static ForgeConfigSpec.BooleanValue AUTO_REPLACE_ON_PLACE;
    // Probability (0.0 - 1.0) that a placement will be converted
    public static ForgeConfigSpec.DoubleValue AUTO_REPLACE_PLACE_CHANCE;
    public static ForgeConfigSpec.BooleanValue AUTO_REWIND_ON_FATAL;
    public static ForgeConfigSpec.BooleanValue DISABLE_AUTO_REWIND_WITH_GRAVESTONE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("general");

        REWIND_SECONDS = builder.comment("Rewind time in seconds")
                .defineInRange("rewind_seconds", 10, 1, 60);

        COOLDOWN_MINUTES = builder.comment("Cooldown in minutes")
                .defineInRange("cooldown_minutes", 5, 1, 60);

        XP_COST = builder.comment("XP levels consumed per rewind")
                .defineInRange("xp_cost", 0, 0, 100);

        DROP_REMOVE_RADIUS = builder.comment("Radius to remove dropped items on rewind")
                .defineInRange("drop_remove_radius", 100, 50, 200);

        // Auto-seed spawn area with scarlet_ore on server start (helps new worlds)
        AUTO_SEED_SPAWN = builder.comment("Automatically seed scarlet_ore around spawn at server start")
                .define("auto_seed_spawn", true);

        AUTO_SEED_RADIUS = builder.comment("Chunk radius around spawn to auto-seed")
                .defineInRange("auto_seed_radius_chunks", 8, 1, 64);

        AUTO_SEED_SAMPLES = builder.comment("Number of samples per chunk when auto-seeding spawn area")
                .defineInRange("auto_seed_samples_per_chunk", 256, 16, 4096);

        AUTO_SEED_CHANCE = builder.comment("Replacement chance (0.0 - 1.0) used during auto-seed")
                .defineInRange("auto_seed_chance", 0.05, 0.0, 1.0);

        // Backwards-compatible: previous option to only replace blocks placed by creative players
        AUTO_REPLACE_ON_CREATIVE_PLACE = builder.comment("Replace diamond-type blocks placed by creative players with scarlet_ore")
                .define("auto_replace_on_creative_place", true);

        AUTO_REPLACE_ON_PLACE = builder.comment("When true, diamond/ds/ancient blocks placed by any player may be converted to scarlet_ore")
                .define("auto_replace_on_place", true);

        AUTO_REPLACE_PLACE_CHANCE = builder.comment("Chance (0.0 - 1.0) that a placement is converted to scarlet_ore")
                .defineInRange("auto_replace_place_chance", 0.05D, 0.0D, 1.0D);

        AUTO_REWIND_ON_FATAL = builder.comment("Automatically attempt to rewind when a player receives a lethal hit")
                .define("auto_rewind_on_fatal", true);

        DISABLE_AUTO_REWIND_WITH_GRAVESTONE = builder.comment("Disable auto-rewind when a gravestone mod is detected to prevent conflicts (default: false to keep auto-rewind enabled)")
                .define("disable_auto_rewind_with_gravestone", false);

        // Enchantment configuration
        ENCHANT_RARITY = builder.comment("Rarity of the Time Warp enchantment").defineEnum("enchant_rarity", Rarity.VERY_RARE);
        SPACE_ENCHANT_RARITY = builder.comment("Rarity of the Space enchantment").defineEnum("space_enchant_rarity", Rarity.VERY_RARE);
        // numeric costs used when applying from table/anvil (level-based calculations override data pack)
        ENCHANT_MIN_COST = builder.comment("Minimum XP cost displayed for the enchantment").defineInRange("enchant_min_cost", 80, 0, 1000);
        ENCHANT_MAX_COST = builder.comment("Maximum XP cost displayed for the enchantment").defineInRange("enchant_max_cost", 150, 0, 1000);
        ENCHANT_BOOK_LOOT_CHANCE = builder.comment("Chance that a Time Warp enchanted book will appear in a loot chest. Set to 0 to disable (villager trade only). ").defineInRange("enchant_book_loot_chance", 0.0D, 0.0D, 1.0D);
        ENCHANT_VILLAGER_TRADE_ENABLED = builder.comment("Enable librarian villagers to trade a Time Warp enchanted book").define("enchant_villager_trade_enabled", true);
        ENCHANT_VILLAGER_EMERALD_COST = builder.comment("Emerald cost for the Time Warp enchanted book trade").defineInRange("enchant_villager_emerald_cost", 40, 1, 64);

        builder.pop();

        GENERAL_SPEC = builder.build();
    }
}
