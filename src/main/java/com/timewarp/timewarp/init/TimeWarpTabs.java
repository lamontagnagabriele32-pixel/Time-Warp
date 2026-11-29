package com.timewarp.timewarp.init;

import com.timewarp.timewarp.TimeWarp;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class TimeWarpTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TimeWarp.MODID);

    public static final RegistryObject<CreativeModeTab> TIMEWARP_TAB = TABS.register("timewarp_tab", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.timewarp"))
        .icon(() -> new ItemStack(TimeWarpItems.VOID_ARCH_ITEM.get()))
        .displayItems((features, output) -> {
            VoidTerrainBlocks.addToTab(output);
            // Pietra Void
            output.accept(TimeWarpItems.VOID_STONE_ITEM.get());
            output.accept(TimeWarpItems.VOID_STONE_STAIRS_ITEM.get());
            output.accept(TimeWarpItems.VOID_STONE_SLAB_ITEM.get());
            output.accept(TimeWarpItems.VOID_COBBLESTONE_ITEM.get());
            output.accept(TimeWarpItems.VOID_COBBLESTONE_STAIRS_ITEM.get());
            output.accept(TimeWarpItems.VOID_COBBLESTONE_SLAB_ITEM.get());
            output.accept(TimeWarpItems.POLISHED_VOID_STONE_ITEM.get());
            output.accept(TimeWarpItems.POLISHED_VOID_STONE_STAIRS_ITEM.get());
            output.accept(TimeWarpItems.POLISHED_VOID_STONE_SLAB_ITEM.get());
            output.accept(TimeWarpItems.CHISELED_VOID_STONE_ITEM.get());
            output.accept(TimeWarpItems.VOID_STONE_PILLAR_ITEM.get());
            output.accept(TimeWarpItems.VOID_STONE_BRICKS_ITEM.get());
            output.accept(TimeWarpItems.VOID_STONE_BRICKS_STAIRS_ITEM.get());
            output.accept(TimeWarpItems.VOID_STONE_BRICKS_SLAB_ITEM.get());
            output.accept(TimeWarpItems.CRACKED_VOID_STONE_BRICKS_ITEM.get());
            output.accept(TimeWarpItems.VOID_STONE_TILES_ITEM.get());
            output.accept(TimeWarpItems.VOID_STONE_TILES_STAIRS_ITEM.get());
            output.accept(TimeWarpItems.VOID_STONE_TILES_SLAB_ITEM.get());
            output.accept(TimeWarpItems.CRACKED_VOID_STONE_TILES_ITEM.get());
            output.accept(TimeWarpItems.VOID_BRICKS_ITEM.get());
            output.accept(TimeWarpItems.VOID_BRICKS_STAIRS_ITEM.get());
            output.accept(TimeWarpItems.VOID_BRICKS_SLAB_ITEM.get());

            // Ardesia Void
            output.accept(TimeWarpItems.VOID_DEEPSLATE_ITEM.get());
            output.accept(TimeWarpItems.VOID_DEEPSLATE_STAIRS_ITEM.get());
            output.accept(TimeWarpItems.VOID_DEEPSLATE_SLAB_ITEM.get());
            output.accept(TimeWarpItems.POLISHED_VOID_DEEPSLATE_ITEM.get());
            output.accept(TimeWarpItems.POLISHED_VOID_DEEPSLATE_STAIRS_ITEM.get());
            output.accept(TimeWarpItems.POLISHED_VOID_DEEPSLATE_SLAB_ITEM.get());
            output.accept(TimeWarpItems.CHISELED_VOID_DEEPSLATE_ITEM.get());
            output.accept(TimeWarpItems.VOID_DEEPSLATE_BRICKS_ITEM.get());
            output.accept(TimeWarpItems.VOID_DEEPSLATE_BRICKS_STAIRS_ITEM.get());
            output.accept(TimeWarpItems.VOID_DEEPSLATE_BRICKS_SLAB_ITEM.get());
            output.accept(TimeWarpItems.CRACKED_VOID_DEEPSLATE_BRICKS_ITEM.get());
            output.accept(TimeWarpItems.VOID_DEEPSLATE_TILES_ITEM.get());
            output.accept(TimeWarpItems.VOID_DEEPSLATE_TILES_STAIRS_ITEM.get());
            output.accept(TimeWarpItems.VOID_DEEPSLATE_TILES_SLAB_ITEM.get());
            output.accept(TimeWarpItems.CRACKED_VOID_DEEPSLATE_TILES_ITEM.get());

            // Architecture and carved inlays
            output.accept(TimeWarpItems.VOID_FLOOR_TILE_ITEM.get());
            output.accept(TimeWarpItems.VOID_DECORATIVE_EDGE_ITEM.get());
            output.accept(TimeWarpItems.VOID_ARCH_ITEM.get());
            output.accept(TimeWarpItems.ANCIENT_VOID_PILLAR_ITEM.get());
            output.accept(TimeWarpItems.ANCIENT_RUNE_PILLAR_ITEM.get());
            output.accept(TimeWarpItems.RUNE_DEEPSLATE_ITEM.get());
            output.accept(TimeWarpItems.TEMPORAL_DEEPSLATE_ITEM.get());
            output.accept(TimeWarpItems.TEMPORAL_CIRCLE_ITEM.get());

            // Ore and crystals
            output.accept(TimeWarpItems.VOID_ORE_ITEM.get());
            output.accept(TimeWarpItems.TEMPORALITE_ORE_ITEM.get());
            output.accept(TimeWarpItems.DEEPSLATE_TEMPORALITE_ORE_ITEM.get());
            output.accept(TimeWarpItems.TEMPORALITE_BLOCK_ITEM.get());
            output.accept(TimeWarpItems.TEMPORAL_CRYSTAL_CLUSTER_ITEM.get());

            // Workstations and storage
            output.accept(TimeWarpItems.ANCIENT_CACHE_ITEM.get());
            output.accept(TimeWarpItems.ANCIENT_CONSOLE_1_ITEM.get());
            output.accept(TimeWarpItems.ANCIENT_CONSOLE_2_ITEM.get());
            output.accept(TimeWarpItems.ANCIENT_MODULE_ITEM.get());
            output.accept(TimeWarpItems.ANCIENT_HOLOGRAM_PROJECTOR_ITEM.get());
            output.accept(TimeWarpItems.ANCIENT_RESEARCH_DEVICE_ITEM.get());
            output.accept(TimeWarpItems.RUNE_RESEARCH_TABLE_ITEM.get());
            output.accept(TimeWarpItems.CRYSTAL_RESONATOR_ITEM.get());
            output.accept(TimeWarpItems.RUNE_ALTAR_ITEM.get());
            output.accept(TimeWarpItems.TEMPORAL_ENERGY_CELL_ITEM.get());
            output.accept(TimeWarpItems.TEMPORAL_FORGE_ITEM.get());

            // Shrine relics
            output.accept(TimeWarpItems.RUNE_CORE_STABILITY_ITEM.get());
            output.accept(TimeWarpItems.RUNE_CORE_FLOW_ITEM.get());
            output.accept(TimeWarpItems.RUNE_CORE_ECHO_ITEM.get());
            output.accept(TimeWarpItems.RUNE_CORE_CONVERGENCE_ITEM.get());
            output.accept(TimeWarpItems.TEMPORAL_GATE_CORE_ITEM.get());

            // Materials, recordings, tools and equipment
            output.accept(TimeWarpItems.SCARLET_INGOT.get());
            output.accept(TimeWarpItems.SCARLET_TEMPLATE.get());
            output.accept(TimeWarpItems.SCARLET_HELMET.get());
            output.accept(TimeWarpItems.SCARLET_CHESTPLATE.get());
            output.accept(TimeWarpItems.SCARLET_LEGGINGS.get());
            output.accept(TimeWarpItems.SCARLET_BOOTS.get());
            output.accept(TimeWarpItems.SCARLET_SWORD.get());
            output.accept(TimeWarpItems.SCARLET_PICKAXE.get());
            output.accept(TimeWarpItems.SCARLET_AXE.get());
            output.accept(TimeWarpItems.SCARLET_HOE.get());
            output.accept(TimeWarpItems.SCARLET_SHOVEL.get());
            output.accept(TimeWarpItems.TEMPORALITE.get());
            output.accept(TimeWarpItems.MEMORY_CRYSTAL_001.get());
            output.accept(TimeWarpItems.MEMORY_CRYSTAL_002.get());
            output.accept(TimeWarpItems.MEMORY_CRYSTAL_003.get());
            output.accept(TimeWarpItems.MEMORY_CRYSTAL_004.get());
            output.accept(TimeWarpItems.MEMORY_CRYSTAL_005.get());
            output.accept(TimeWarpItems.MEMORY_CRYSTAL_006.get());
            output.accept(TimeWarpItems.MEMORY_CRYSTAL_007.get());
            output.accept(TimeWarpItems.VOID_SHARD.get());
            output.accept(TimeWarpItems.VOIDFORGED_INGOT.get());
            output.accept(TimeWarpItems.VOID_UPGRADE_SMITHING_TEMPLATE.get());
            output.accept(TimeWarpItems.VOID_SWORD.get());
            output.accept(TimeWarpItems.VOID_PICKAXE.get());
            output.accept(TimeWarpItems.VOID_AXE.get());
            output.accept(TimeWarpItems.VOID_HOE.get());
            output.accept(TimeWarpItems.VOID_SHOVEL.get());
            output.accept(TimeWarpItems.VOIDSCARLET_HELMET.get());
            output.accept(TimeWarpItems.VOIDSCARLET_CHESTPLATE.get());
            output.accept(TimeWarpItems.VOIDSCARLET_LEGGINGS.get());
            output.accept(TimeWarpItems.VOIDSCARLET_BOOTS.get());
            output.accept(TimeWarpItems.TEMPORALITE_SWORD.get());
            output.accept(TimeWarpItems.TEMPORALITE_PICKAXE.get());
            output.accept(TimeWarpItems.TEMPORALITE_AXE.get());
            output.accept(TimeWarpItems.TEMPORALITE_HOE.get());
            output.accept(TimeWarpItems.TEMPORALITE_SHOVEL.get());
            output.accept(TimeWarpItems.TEMPORALITE_HELMET.get());
            output.accept(TimeWarpItems.TEMPORALITE_CHESTPLATE.get());
            output.accept(TimeWarpItems.TEMPORALITE_LEGGINGS.get());
            output.accept(TimeWarpItems.TEMPORALITE_BOOTS.get());
            output.accept(TimeWarpItems.TEMPORAL_RUNE.get());
            output.accept(TimeWarpItems.RUNE_STABILITY.get());
            output.accept(TimeWarpItems.RUNE_FLOW.get());
            output.accept(TimeWarpItems.RUNE_ECHO.get());
            output.accept(TimeWarpItems.RUNE_CONVERGENCE.get());
            output.accept(TimeWarpItems.TEMPORALITE_UPGRADE_SMITHING_TEMPLATE.get());
        })
        .build());
}
