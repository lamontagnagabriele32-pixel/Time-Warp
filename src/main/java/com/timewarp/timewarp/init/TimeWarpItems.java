package com.timewarp.timewarp.init;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.init.TimeWarpArmorMaterials;
import com.timewarp.timewarp.item.ScarletIngotItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import com.timewarp.timewarp.init.TimeWarpBlocks;

public class TimeWarpItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, TimeWarp.MODID);

    public static final RegistryObject<Item> SCARLET_HELMET = ITEMS.register("scarlet_helmet",
        () -> new ArmorItem(TimeWarpArmorMaterials.CHRONO, ArmorItem.Type.HELMET, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> SCARLET_CHESTPLATE = ITEMS.register("scarlet_chestplate",
        () -> new ArmorItem(TimeWarpArmorMaterials.CHRONO, ArmorItem.Type.CHESTPLATE, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> SCARLET_LEGGINGS = ITEMS.register("scarlet_leggings",
        () -> new ArmorItem(TimeWarpArmorMaterials.CHRONO, ArmorItem.Type.LEGGINGS, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> SCARLET_BOOTS = ITEMS.register("scarlet_boots",
        () -> new ArmorItem(TimeWarpArmorMaterials.CHRONO, ArmorItem.Type.BOOTS, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> SCARLET_INGOT = ITEMS.register("scarlet_ingot",
        () -> new ScarletIngotItem(new Item.Properties().rarity(Rarity.RARE).fireResistant()));

    public static final RegistryObject<Item> SCARLET_TEMPLATE = ITEMS.register("scarlet_template",
        () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    // Scarlet tools
    public static final RegistryObject<Item> SCARLET_SWORD = ITEMS.register("scarlet_sword",
        () -> new SwordItem(TimeWarpArmorMaterials.SCARLET_TIER, 3, -2.4F, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    // Legacy: "Scarlet Blade" was renamed to "Scarlet Sword" (identical stats/tier,
    // same texture -- see scarlet_sword.json item model, which still points at the
    // scarlet_blade texture). The old crafting recipe was removed so nobody can obtain
    // a NEW one, but the item registration itself must stay -- deleting it outright
    // would mean any scarlet_blade already sitting in an existing player's inventory
    // silently turns into nothing the next time that save loads, since Minecraft drops
    // unknown item IDs on deserialization. Kept registered purely so
    // ScarletBladeMigration can find it and swap it for a real scarlet_sword before
    // that happens; not added to any creative tab.
    public static final RegistryObject<Item> SCARLET_BLADE_LEGACY = ITEMS.register("scarlet_blade",
        () -> new com.timewarp.timewarp.item.ScarletBladeItem(TimeWarpArmorMaterials.SCARLET_TIER, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> SCARLET_PICKAXE = ITEMS.register("scarlet_pickaxe",
        () -> new PickaxeItem(TimeWarpArmorMaterials.SCARLET_TIER, 1, -2.8F, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> SCARLET_AXE = ITEMS.register("scarlet_axe",
        () -> new AxeItem(TimeWarpArmorMaterials.SCARLET_TIER, 5.0F, -3.0F, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> SCARLET_HOE = ITEMS.register("scarlet_hoe",
        () -> new HoeItem(TimeWarpArmorMaterials.SCARLET_TIER, -2, -1.0F, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> SCARLET_SHOVEL = ITEMS.register("scarlet_shovel",
        () -> new ShovelItem(TimeWarpArmorMaterials.SCARLET_TIER, 1.5F, -3.0F, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    // Scarlet ore item/block registrations removed.
    
    // Void items
    public static final RegistryObject<Item> VOID_SHARD = ITEMS.register("void_shard",
        () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    
    public static final RegistryObject<Item> VOIDFORGED_INGOT = ITEMS.register("voidforged_ingot",
        () -> new Item(new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    
    public static final RegistryObject<Item> VOID_UPGRADE_SMITHING_TEMPLATE = ITEMS.register("void_upgrade_smithing_template",
        () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    // Continues the upgrade-template chain one tier further: Scarlet Template ->
    // Void Template -> this. Used by the Temporalite smithing recipes below the same
    // way the Void template is used for Scarlet -> Void.
    public static final RegistryObject<Item> TEMPORALITE_UPGRADE_SMITHING_TEMPLATE = ITEMS.register("temporalite_upgrade_smithing_template",
        () -> new Item(new Item.Properties().rarity(Rarity.EPIC)));
    
    // Void tools
    public static final RegistryObject<Item> VOID_SWORD = ITEMS.register("void_sword",
        () -> new SwordItem(TimeWarpArmorMaterials.VOID_TIER, 3, -2.4F, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> VOID_PICKAXE = ITEMS.register("void_pickaxe",
        () -> new PickaxeItem(TimeWarpArmorMaterials.VOID_TIER, 1, -2.8F, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> VOID_AXE = ITEMS.register("void_axe",
        () -> new AxeItem(TimeWarpArmorMaterials.VOID_TIER, 6.0F, -3.0F, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> VOID_HOE = ITEMS.register("void_hoe",
        () -> new HoeItem(TimeWarpArmorMaterials.VOID_TIER, -3, -1.0F, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> VOID_SHOVEL = ITEMS.register("void_shovel",
        () -> new ShovelItem(TimeWarpArmorMaterials.VOID_TIER, 2.0F, -3.0F, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));
    
    // Void block items
    public static final RegistryObject<Item> ANCIENT_CACHE_ITEM = ITEMS.register("ancient_cache",
            () -> new BlockItem(TimeWarpBlocks.ANCIENT_CACHE.get(), new Item.Properties()));
    public static final RegistryObject<Item> TEMPORAL_CRYSTAL_CLUSTER_ITEM = ITEMS.register("temporal_crystal_cluster",
            () -> new BlockItem(TimeWarpBlocks.TEMPORAL_CRYSTAL_CLUSTER.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_STONE_ITEM = ITEMS.register("void_stone",
        () -> new BlockItem(TimeWarpBlocks.VOID_STONE.get(), new Item.Properties()));
    
    public static final RegistryObject<Item> VOID_COBBLESTONE_ITEM = ITEMS.register("void_cobblestone",
        () -> new BlockItem(TimeWarpBlocks.VOID_COBBLESTONE.get(), new Item.Properties()));
    
    public static final RegistryObject<Item> VOID_ORE_ITEM = ITEMS.register("void_ore",
        () -> new BlockItem(TimeWarpBlocks.VOID_ORE.get(), new Item.Properties()));
    
    // ---- Void Stone family ----
    public static final RegistryObject<Item> VOID_STONE_BRICKS_ITEM = ITEMS.register("void_stone_bricks",
        () -> new BlockItem(TimeWarpBlocks.VOID_STONE_BRICKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> CRACKED_VOID_STONE_BRICKS_ITEM = ITEMS.register("cracked_void_stone_bricks",
        () -> new BlockItem(TimeWarpBlocks.CRACKED_VOID_STONE_BRICKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> VOID_STONE_TILES_ITEM = ITEMS.register("void_stone_tiles",
        () -> new BlockItem(TimeWarpBlocks.VOID_STONE_TILES.get(), new Item.Properties()));
    public static final RegistryObject<Item> CRACKED_VOID_STONE_TILES_ITEM = ITEMS.register("cracked_void_stone_tiles",
        () -> new BlockItem(TimeWarpBlocks.CRACKED_VOID_STONE_TILES.get(), new Item.Properties()));
    public static final RegistryObject<Item> POLISHED_VOID_STONE_ITEM = ITEMS.register("polished_void_stone",
        () -> new BlockItem(TimeWarpBlocks.POLISHED_VOID_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> CHISELED_VOID_STONE_ITEM = ITEMS.register("chiseled_void_stone",
        () -> new BlockItem(TimeWarpBlocks.CHISELED_VOID_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> VOID_STONE_PILLAR_ITEM = ITEMS.register("void_stone_pillar",
        () -> new BlockItem(TimeWarpBlocks.VOID_STONE_PILLAR.get(), new Item.Properties()));
    
    public static final RegistryObject<Item> VOID_BRICKS_ITEM = ITEMS.register("void_bricks",
        () -> new BlockItem(TimeWarpBlocks.VOID_BRICKS.get(), new Item.Properties()));

    // ---- 3.0.0 — Void Deepslate System block items ----
    public static final RegistryObject<Item> VOID_DEEPSLATE_ITEM = ITEMS.register("void_deepslate",
        () -> new BlockItem(TimeWarpBlocks.VOID_DEEPSLATE.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_DEEPSLATE_BRICKS_ITEM = ITEMS.register("void_deepslate_bricks",
        () -> new BlockItem(TimeWarpBlocks.VOID_DEEPSLATE_BRICKS.get(), new Item.Properties()));

    public static final RegistryObject<Item> CRACKED_VOID_DEEPSLATE_BRICKS_ITEM = ITEMS.register("cracked_void_deepslate_bricks",
        () -> new BlockItem(TimeWarpBlocks.CRACKED_VOID_DEEPSLATE_BRICKS.get(), new Item.Properties()));

    public static final RegistryObject<Item> POLISHED_VOID_DEEPSLATE_ITEM = ITEMS.register("polished_void_deepslate",
        () -> new BlockItem(TimeWarpBlocks.POLISHED_VOID_DEEPSLATE.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_DEEPSLATE_TILES_ITEM = ITEMS.register("void_deepslate_tiles",
        () -> new BlockItem(TimeWarpBlocks.VOID_DEEPSLATE_TILES.get(), new Item.Properties()));

    public static final RegistryObject<Item> CRACKED_VOID_DEEPSLATE_TILES_ITEM = ITEMS.register("cracked_void_deepslate_tiles",
        () -> new BlockItem(TimeWarpBlocks.CRACKED_VOID_DEEPSLATE_TILES.get(), new Item.Properties()));

    public static final RegistryObject<Item> CHISELED_VOID_DEEPSLATE_ITEM = ITEMS.register("chiseled_void_deepslate",
        () -> new BlockItem(TimeWarpBlocks.CHISELED_VOID_DEEPSLATE.get(), new Item.Properties()));

    public static final RegistryObject<Item> RUNE_DEEPSLATE_ITEM = ITEMS.register("rune_deepslate",
        () -> new BlockItem(TimeWarpBlocks.RUNE_DEEPSLATE.get(), new Item.Properties()));

    public static final RegistryObject<Item> TEMPORAL_DEEPSLATE_ITEM = ITEMS.register("temporal_deepslate",
        () -> new BlockItem(TimeWarpBlocks.TEMPORAL_DEEPSLATE.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_FLOOR_TILE_ITEM = ITEMS.register("void_floor_tile",
        () -> new BlockItem(TimeWarpBlocks.VOID_FLOOR_TILE.get(), new Item.Properties()));

    public static final RegistryObject<Item> TEMPORAL_CIRCLE_ITEM = ITEMS.register("temporal_circle",
        () -> new BlockItem(TimeWarpBlocks.TEMPORAL_CIRCLE.get(), new Item.Properties()));

    // ---- 3.0.0 — Architecture block items ----
    public static final RegistryObject<Item> VOID_DECORATIVE_EDGE_ITEM = ITEMS.register("void_decorative_edge",
        () -> new BlockItem(TimeWarpBlocks.VOID_DECORATIVE_EDGE.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_ARCH_ITEM = ITEMS.register("void_arch",
        () -> new BlockItem(TimeWarpBlocks.VOID_ARCH.get(), new Item.Properties()));

    public static final RegistryObject<Item> ANCIENT_VOID_PILLAR_ITEM = ITEMS.register("ancient_void_pillar",
        () -> new BlockItem(TimeWarpBlocks.ANCIENT_VOID_PILLAR.get(), new Item.Properties()));

    public static final RegistryObject<Item> ANCIENT_RUNE_PILLAR_ITEM = ITEMS.register("ancient_rune_pillar",
        () -> new BlockItem(TimeWarpBlocks.ANCIENT_RUNE_PILLAR.get(), new Item.Properties()));

    // ---- 3.0.0 — Temporal Technology ----

    // Raw crystalline resource. No source is implemented yet for how the player obtains it
    // (world generation phase, still to come) — registering the item now so the Forge's
    // slot logic and recipes can already reference it.
    public static final RegistryObject<Item> TEMPORALITE = ITEMS.register("temporalite",
        () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> TEMPORALITE_BLOCK_ITEM = ITEMS.register("temporalite_block",
        () -> new BlockItem(TimeWarpBlocks.TEMPORALITE_BLOCK.get(), new Item.Properties()));

    public static final RegistryObject<Item> TEMPORALITE_ORE_ITEM = ITEMS.register("temporalite_ore",
        () -> new BlockItem(TimeWarpBlocks.TEMPORALITE_ORE.get(), new Item.Properties()));

    public static final RegistryObject<Item> DEEPSLATE_TEMPORALITE_ORE_ITEM = ITEMS.register("deepslate_temporalite_ore",
        () -> new BlockItem(TimeWarpBlocks.DEEPSLATE_TEMPORALITE_ORE.get(), new Item.Properties()));

    public static final RegistryObject<Item> TEMPORAL_FORGE_ITEM = ITEMS.register("temporal_forge",
        () -> new BlockItem(TimeWarpBlocks.TEMPORAL_FORGE.get(), new Item.Properties()));

    // Locked for now: placing any of these already drives the full Temporal Gate
    // activation sequence (see GateActivationState / TemporalGateCoreBlockEntity),
    // but the Temporal Chamber structure meant to be their intended source (spec
    // section 21-22) doesn't exist in worldgen yet. LockedBlockItem keeps them
    // craftable/holdable for testing without letting them be placed prematurely --
    // swap back to a plain BlockItem once the Chamber ships.
    public static final RegistryObject<Item> RUNE_CORE_STABILITY_ITEM = ITEMS.register("rune_core_stability",
        () -> new com.timewarp.timewarp.item.LockedBlockItem(TimeWarpBlocks.RUNE_CORE_STABILITY.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> RUNE_CORE_FLOW_ITEM = ITEMS.register("rune_core_flow",
        () -> new com.timewarp.timewarp.item.LockedBlockItem(TimeWarpBlocks.RUNE_CORE_FLOW.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> RUNE_CORE_ECHO_ITEM = ITEMS.register("rune_core_echo",
        () -> new com.timewarp.timewarp.item.LockedBlockItem(TimeWarpBlocks.RUNE_CORE_ECHO.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> RUNE_CORE_CONVERGENCE_ITEM = ITEMS.register("rune_core_convergence",
        () -> new com.timewarp.timewarp.item.LockedBlockItem(TimeWarpBlocks.RUNE_CORE_CONVERGENCE.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> TEMPORAL_GATE_CORE_ITEM = ITEMS.register("temporal_gate_core",
        () -> new BlockItem(TimeWarpBlocks.TEMPORAL_GATE_CORE.get(), new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> ANCIENT_CONSOLE_1_ITEM = ITEMS.register("ancient_console_1",
        () -> new BlockItem(TimeWarpBlocks.ANCIENT_CONSOLE_1.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> ANCIENT_CONSOLE_2_ITEM = ITEMS.register("ancient_console_2",
        () -> new BlockItem(TimeWarpBlocks.ANCIENT_CONSOLE_2.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> ANCIENT_HOLOGRAM_PROJECTOR_ITEM = ITEMS.register("ancient_hologram_projector",
        () -> new BlockItem(TimeWarpBlocks.ANCIENT_HOLOGRAM_PROJECTOR.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> ANCIENT_MODULE_ITEM = ITEMS.register("ancient_module",
        () -> new BlockItem(TimeWarpBlocks.ANCIENT_MODULE.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> TEMPORAL_ENERGY_CELL_ITEM = ITEMS.register("temporal_energy_cell",
        () -> new BlockItem(TimeWarpBlocks.TEMPORAL_ENERGY_CELL.get(), new Item.Properties().rarity(Rarity.RARE)));

    // ---- Memory Crystals (narrative items, non-stackable, EPIC) ----
    public static final RegistryObject<Item> MEMORY_CRYSTAL_001 = ITEMS.register("memory_crystal_001",
        () -> new com.timewarp.timewarp.item.MemoryCrystalItem(1));
    public static final RegistryObject<Item> MEMORY_CRYSTAL_002 = ITEMS.register("memory_crystal_002",
        () -> new com.timewarp.timewarp.item.MemoryCrystalItem(2));
    public static final RegistryObject<Item> MEMORY_CRYSTAL_003 = ITEMS.register("memory_crystal_003",
        () -> new com.timewarp.timewarp.item.MemoryCrystalItem(3));
    public static final RegistryObject<Item> MEMORY_CRYSTAL_004 = ITEMS.register("memory_crystal_004",
        () -> new com.timewarp.timewarp.item.MemoryCrystalItem(4));
    public static final RegistryObject<Item> MEMORY_CRYSTAL_005 = ITEMS.register("memory_crystal_005",
        () -> new com.timewarp.timewarp.item.MemoryCrystalItem(5));
    public static final RegistryObject<Item> MEMORY_CRYSTAL_006 = ITEMS.register("memory_crystal_006",
        () -> new com.timewarp.timewarp.item.MemoryCrystalItem(6));
    public static final RegistryObject<Item> MEMORY_CRYSTAL_007 = ITEMS.register("memory_crystal_007",
        () -> new com.timewarp.timewarp.item.MemoryCrystalItem(7));
    
    // Voidscarlet armor
    public static final RegistryObject<Item> VOIDSCARLET_HELMET = ITEMS.register("voidscarlet_helmet",
        () -> new ArmorItem(TimeWarpArmorMaterials.VOIDSCARLET, ArmorItem.Type.HELMET, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));
    
    public static final RegistryObject<Item> VOIDSCARLET_CHESTPLATE = ITEMS.register("voidscarlet_chestplate",
        () -> new ArmorItem(TimeWarpArmorMaterials.VOIDSCARLET, ArmorItem.Type.CHESTPLATE, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));
    
    public static final RegistryObject<Item> VOIDSCARLET_LEGGINGS = ITEMS.register("voidscarlet_leggings",
        () -> new ArmorItem(TimeWarpArmorMaterials.VOIDSCARLET, ArmorItem.Type.LEGGINGS, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));
    
    public static final RegistryObject<Item> VOIDSCARLET_BOOTS = ITEMS.register("voidscarlet_boots",
        () -> new ArmorItem(TimeWarpArmorMaterials.VOIDSCARLET, ArmorItem.Type.BOOTS, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    // ---- Temporalite tools & armor ----
    public static final RegistryObject<Item> TEMPORALITE_SWORD = ITEMS.register("temporalite_sword",
        () -> new SwordItem(TimeWarpArmorMaterials.TEMPORALITE_TIER, 3, -2.4F, new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> TEMPORALITE_PICKAXE = ITEMS.register("temporalite_pickaxe",
        () -> new PickaxeItem(TimeWarpArmorMaterials.TEMPORALITE_TIER, 1, -2.8F, new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> TEMPORALITE_AXE = ITEMS.register("temporalite_axe",
        () -> new AxeItem(TimeWarpArmorMaterials.TEMPORALITE_TIER, 6.0F, -3.0F, new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> TEMPORALITE_HOE = ITEMS.register("temporalite_hoe",
        () -> new HoeItem(TimeWarpArmorMaterials.TEMPORALITE_TIER, -3, -1.0F, new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> TEMPORALITE_SHOVEL = ITEMS.register("temporalite_shovel",
        () -> new ShovelItem(TimeWarpArmorMaterials.TEMPORALITE_TIER, 2.0F, -3.0F, new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> TEMPORALITE_HELMET = ITEMS.register("temporalite_helmet",
        () -> new ArmorItem(TimeWarpArmorMaterials.TEMPORALITE, ArmorItem.Type.HELMET, new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> TEMPORALITE_CHESTPLATE = ITEMS.register("temporalite_chestplate",
        () -> new ArmorItem(TimeWarpArmorMaterials.TEMPORALITE, ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> TEMPORALITE_LEGGINGS = ITEMS.register("temporalite_leggings",
        () -> new ArmorItem(TimeWarpArmorMaterials.TEMPORALITE, ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> TEMPORALITE_BOOTS = ITEMS.register("temporalite_boots",
        () -> new ArmorItem(TimeWarpArmorMaterials.TEMPORALITE, ArmorItem.Type.BOOTS, new Item.Properties().rarity(Rarity.EPIC)));

    // Catalyst item for empowering the Time Warp enchantment beyond what the enchanting
    // table alone rolls — combine an enchanted item/book with itself at the anvil to raise
    // levels (now that max_level is 5 in time_warp.json); this item is the craftable path
    // to acquiring enough duplicates instead of relying purely on drops/trades.
    public static final RegistryObject<Item> TEMPORAL_RUNE = ITEMS.register("temporal_rune",
        () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    // The four typed Runes. Obtained via RandomRuneRecipe (Temporalite + Void Deepslate
    // -> one random Rune, timewarp:random_rune), not a fixed shaped recipe -- a data-
    // driven recipe can't express "pick one of four possible outputs". They exist purely
    // to feed the Rune Altar's Time Warp enchantment upgrade (any one Rune advances the
    // enchantment by one level; going from level 1 to the enchantment's max, 5, takes
    // exactly four uses). They are NOT an ingredient for the Rune Core blocks — those
    // still take plain Temporalite (see rune_core_stability.json etc.); an older version
    // of this comment claimed otherwise and was wrong.
    public static final RegistryObject<Item> RUNE_STABILITY = ITEMS.register("rune_stability",
        () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> RUNE_FLOW = ITEMS.register("rune_flow",
        () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> RUNE_ECHO = ITEMS.register("rune_echo",
        () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> RUNE_CONVERGENCE = ITEMS.register("rune_convergence",
        () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    // Internal marker items: not obtainable in survival/creative (deliberately left out of
    // TimeWarpTabs), they exist purely so the vanilla item-cooldown system has something
    // dedicated to key against for the HUD status icons, instead of piggy-backing on an
    // unrelated existing item like an ingot or shard that the player might actually be holding.
    public static final RegistryObject<Item> TIMEWARP_CORE = ITEMS.register("timewarp_core",
        () -> new Item(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> RECALL_CORE = ITEMS.register("recall_core",
        () -> new Item(new Item.Properties().stacksTo(1)));

    // ---- Stairs & Slabs items ----

    public static final RegistryObject<Item> VOID_STONE_STAIRS_ITEM = ITEMS.register("void_stone_stairs",
        () -> new BlockItem(TimeWarpBlocks.VOID_STONE_STAIRS.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_STONE_SLAB_ITEM = ITEMS.register("void_stone_slab",
        () -> new BlockItem(TimeWarpBlocks.VOID_STONE_SLAB.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_COBBLESTONE_STAIRS_ITEM = ITEMS.register("void_cobblestone_stairs",
        () -> new BlockItem(TimeWarpBlocks.VOID_COBBLESTONE_STAIRS.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_COBBLESTONE_SLAB_ITEM = ITEMS.register("void_cobblestone_slab",
        () -> new BlockItem(TimeWarpBlocks.VOID_COBBLESTONE_SLAB.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_STONE_BRICKS_STAIRS_ITEM = ITEMS.register("void_stone_bricks_stairs",
        () -> new BlockItem(TimeWarpBlocks.VOID_STONE_BRICKS_STAIRS.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_STONE_BRICKS_SLAB_ITEM = ITEMS.register("void_stone_bricks_slab",
        () -> new BlockItem(TimeWarpBlocks.VOID_STONE_BRICKS_SLAB.get(), new Item.Properties()));

    public static final RegistryObject<Item> POLISHED_VOID_STONE_STAIRS_ITEM = ITEMS.register("polished_void_stone_stairs",
        () -> new BlockItem(TimeWarpBlocks.POLISHED_VOID_STONE_STAIRS.get(), new Item.Properties()));

    public static final RegistryObject<Item> POLISHED_VOID_STONE_SLAB_ITEM = ITEMS.register("polished_void_stone_slab",
        () -> new BlockItem(TimeWarpBlocks.POLISHED_VOID_STONE_SLAB.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_STONE_TILES_STAIRS_ITEM = ITEMS.register("void_stone_tiles_stairs",
        () -> new BlockItem(TimeWarpBlocks.VOID_STONE_TILES_STAIRS.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_STONE_TILES_SLAB_ITEM = ITEMS.register("void_stone_tiles_slab",
        () -> new BlockItem(TimeWarpBlocks.VOID_STONE_TILES_SLAB.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_DEEPSLATE_STAIRS_ITEM = ITEMS.register("void_deepslate_stairs",
        () -> new BlockItem(TimeWarpBlocks.VOID_DEEPSLATE_STAIRS.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_DEEPSLATE_SLAB_ITEM = ITEMS.register("void_deepslate_slab",
        () -> new BlockItem(TimeWarpBlocks.VOID_DEEPSLATE_SLAB.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_DEEPSLATE_BRICKS_STAIRS_ITEM = ITEMS.register("void_deepslate_bricks_stairs",
        () -> new BlockItem(TimeWarpBlocks.VOID_DEEPSLATE_BRICKS_STAIRS.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_DEEPSLATE_BRICKS_SLAB_ITEM = ITEMS.register("void_deepslate_bricks_slab",
        () -> new BlockItem(TimeWarpBlocks.VOID_DEEPSLATE_BRICKS_SLAB.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_DEEPSLATE_TILES_STAIRS_ITEM = ITEMS.register("void_deepslate_tiles_stairs",
        () -> new BlockItem(TimeWarpBlocks.VOID_DEEPSLATE_TILES_STAIRS.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_DEEPSLATE_TILES_SLAB_ITEM = ITEMS.register("void_deepslate_tiles_slab",
        () -> new BlockItem(TimeWarpBlocks.VOID_DEEPSLATE_TILES_SLAB.get(), new Item.Properties()));

    public static final RegistryObject<Item> POLISHED_VOID_DEEPSLATE_STAIRS_ITEM = ITEMS.register("polished_void_deepslate_stairs",
        () -> new BlockItem(TimeWarpBlocks.POLISHED_VOID_DEEPSLATE_STAIRS.get(), new Item.Properties()));

    public static final RegistryObject<Item> POLISHED_VOID_DEEPSLATE_SLAB_ITEM = ITEMS.register("polished_void_deepslate_slab",
        () -> new BlockItem(TimeWarpBlocks.POLISHED_VOID_DEEPSLATE_SLAB.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_BRICKS_STAIRS_ITEM = ITEMS.register("void_bricks_stairs",
        () -> new BlockItem(TimeWarpBlocks.VOID_BRICKS_STAIRS.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOID_BRICKS_SLAB_ITEM = ITEMS.register("void_bricks_slab",
        () -> new BlockItem(TimeWarpBlocks.VOID_BRICKS_SLAB.get(), new Item.Properties()));

    public static final RegistryObject<Item> RUNE_RESEARCH_TABLE_ITEM = ITEMS.register("rune_research_table",
        () -> new BlockItem(TimeWarpBlocks.RUNE_RESEARCH_TABLE.get(), new Item.Properties()));
    public static final RegistryObject<Item> CRYSTAL_RESONATOR_ITEM = ITEMS.register("crystal_resonator",
        () -> new BlockItem(TimeWarpBlocks.CRYSTAL_RESONATOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> ANCIENT_RESEARCH_DEVICE_ITEM = ITEMS.register("ancient_research_device",
        () -> new BlockItem(TimeWarpBlocks.ANCIENT_RESEARCH_DEVICE.get(), new Item.Properties()));

    public static final RegistryObject<Item> RUNE_ALTAR_ITEM = ITEMS.register("rune_altar",
        () -> new BlockItem(TimeWarpBlocks.RUNE_ALTAR.get(), new Item.Properties()));
}
