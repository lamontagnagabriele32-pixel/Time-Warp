package com.timewarp.timewarp.init;

import com.timewarp.timewarp.block.HorizontalRelicBlock;
import com.timewarp.timewarp.block.RelicShapes;

import com.timewarp.timewarp.TimeWarp;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class TimeWarpBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, TimeWarp.MODID);

    public static final RegistryObject<Block> ANCIENT_CACHE = BLOCKS.register("ancient_cache",
            () -> new com.timewarp.timewarp.block.AncientCacheBlock(BlockBehaviour.Properties.of()
                    .strength(3.5f, 6).sound(SoundType.DEEPSLATE_TILES).noOcclusion().requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> TEMPORAL_CRYSTAL_CLUSTER = BLOCKS.register("temporal_crystal_cluster",
            () -> new com.timewarp.timewarp.block.TemporalCrystalClusterBlock(BlockBehaviour.Properties.of()
                    .strength(1.5f).sound(SoundType.AMETHYST_CLUSTER).lightLevel(state -> 5)
                    .noOcclusion().requiresCorrectToolForDrops()));

    // Scarlet ore blocks removed — scarlet materials are smithing-only now.
    
    // Void blocks
    // Upgraded to a RotatedPillarBlock (like vanilla deepslate): side texture differs from the
    // shared top/bottom texture, and the block now has a real AXIS state instead of being a
    // static cube_all. Existing placed blocks simply default to AXIS=Y on next load — harmless.
    public static final RegistryObject<Block> VOID_STONE = BLOCKS.register("void_stone",
        () -> new RotatedPillarBlock(BlockBehaviour.Properties.of()
            .strength(3.0f, 6.0f)
            .requiresCorrectToolForDrops()));
    
    public static final RegistryObject<Block> VOID_COBBLESTONE = BLOCKS.register("void_cobblestone",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(2.0f, 4.0f)
            .requiresCorrectToolForDrops()));

    // ---- Void Stone family (real textures provided by the user) ----
    public static final RegistryObject<Block> VOID_STONE_BRICKS = BLOCKS.register("void_stone_bricks",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f)
            .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> CRACKED_VOID_STONE_BRICKS = BLOCKS.register("cracked_void_stone_bricks",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f)
            .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> VOID_STONE_TILES = BLOCKS.register("void_stone_tiles",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f)
            .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> CRACKED_VOID_STONE_TILES = BLOCKS.register("cracked_void_stone_tiles",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f)
            .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> POLISHED_VOID_STONE = BLOCKS.register("polished_void_stone",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f)
            .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> CHISELED_VOID_STONE = BLOCKS.register("chiseled_void_stone",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f)
            .requiresCorrectToolForDrops()));

    // Fixed orientation on purpose: top and bottom use genuinely different textures (not just a
    // rotated copy of one end texture), so this can't be a RotatedPillarBlock the way void_stone
    // is — see the model JSON for the three distinct face textures.
    public static final RegistryObject<Block> VOID_STONE_PILLAR = BLOCKS.register("void_stone_pillar",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(4.0f, 8.0f)
            .requiresCorrectToolForDrops()));
    
    public static final RegistryObject<Block> VOID_ORE = BLOCKS.register("void_ore",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.0f, 6.0f)));
    
    public static final RegistryObject<Block> VOID_BRICKS = BLOCKS.register("void_bricks",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(4.0f, 8.0f)));

    // ==========================================================
    // 3.0.0 — THE TEMPORAL TECHNOLOGY UPDATE
    // Void Deepslate System — ancient civilization building set.
    // ==========================================================

    public static final RegistryObject<Block> VOID_DEEPSLATE = BLOCKS.register("void_deepslate",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.0f, 6.0f)
            .sound(SoundType.DEEPSLATE)
            .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> VOID_DEEPSLATE_BRICKS = BLOCKS.register("void_deepslate_bricks",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f)
            .sound(SoundType.DEEPSLATE_BRICKS)
            .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> CRACKED_VOID_DEEPSLATE_BRICKS = BLOCKS.register("cracked_void_deepslate_bricks",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f)
            .sound(SoundType.DEEPSLATE_BRICKS)
            .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> POLISHED_VOID_DEEPSLATE = BLOCKS.register("polished_void_deepslate",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f)
            .sound(SoundType.POLISHED_DEEPSLATE)
            .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> VOID_DEEPSLATE_TILES = BLOCKS.register("void_deepslate_tiles",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f)
            .sound(SoundType.DEEPSLATE_TILES)
            .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> CRACKED_VOID_DEEPSLATE_TILES = BLOCKS.register("cracked_void_deepslate_tiles",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f)
            .sound(SoundType.DEEPSLATE_TILES)
            .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> CHISELED_VOID_DEEPSLATE = BLOCKS.register("chiseled_void_deepslate",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f)
            .sound(SoundType.DEEPSLATE_TILES)
            .requiresCorrectToolForDrops()));

    // Engraved with the ancient civilization's runes — a faint residual glow.
    public static final RegistryObject<Block> RUNE_DEEPSLATE = BLOCKS.register("rune_deepslate",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f)
            .sound(SoundType.DEEPSLATE_TILES)
            .lightLevel(state -> 6)
            .requiresCorrectToolForDrops()));

    // Still faintly charged with Temporal Energy — noticeably brighter than rune_deepslate.
    public static final RegistryObject<Block> TEMPORAL_DEEPSLATE = BLOCKS.register("temporal_deepslate",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(4.0f, 6.0f)
            .sound(SoundType.DEEPSLATE_TILES)
            .lightLevel(state -> 8)
            .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> VOID_FLOOR_TILE = BLOCKS.register("void_floor_tile",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.0f, 6.0f)
            .sound(SoundType.DEEPSLATE_TILES)
            .requiresCorrectToolForDrops()));

    // Decorative floor centerpiece used in the Temporal Gate Chamber; pulses with stored energy.
    public static final RegistryObject<Block> TEMPORAL_CIRCLE = BLOCKS.register("temporal_circle",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.0f, 6.0f)
            .sound(SoundType.DEEPSLATE_TILES)
            .lightLevel(state -> 10)
            .requiresCorrectToolForDrops()));

    // ---- Architecture ----

    public static final RegistryObject<Block> VOID_DECORATIVE_EDGE = BLOCKS.register("void_decorative_edge",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.0f, 6.0f)
            .sound(SoundType.DEEPSLATE_TILES)
            .requiresCorrectToolForDrops().noOcclusion()) {
            @Override
            public net.minecraft.world.phys.shapes.VoxelShape getShape(
                    net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.BlockGetter level,
                    net.minecraft.core.BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
                return RelicShapes.VOID_DECORATIVE_EDGE;
            }
        });

    public static final RegistryObject<Block> VOID_ARCH = BLOCKS.register("void_arch",
        () -> new HorizontalRelicBlock(BlockBehaviour.Properties.of()
            .strength(4.0f, 8.0f).sound(SoundType.DEEPSLATE_BRICKS)
            .requiresCorrectToolForDrops().noOcclusion(), RelicShapes.VOID_ARCH));

    // Rotates the shaft and its carved end caps with the placement axis.
    public static final RegistryObject<Block> ANCIENT_VOID_PILLAR = BLOCKS.register("ancient_void_pillar",
        () -> new RotatedPillarBlock(BlockBehaviour.Properties.of()
            .strength(4.0f, 8.0f)
            .sound(SoundType.DEEPSLATE_BRICKS)
            .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> ANCIENT_RUNE_PILLAR = BLOCKS.register("ancient_rune_pillar",
        () -> new RotatedPillarBlock(BlockBehaviour.Properties.of()
            .strength(4.0f, 8.0f)
            .sound(SoundType.DEEPSLATE_BRICKS)
            .lightLevel(state -> 6)
            .requiresCorrectToolForDrops()));

    // ---- Temporal Technology ----

    // Storage block for Temporalite, mirrors vanilla ore-block conventions.
    public static final RegistryObject<Block> TEMPORALITE_BLOCK = BLOCKS.register("temporalite_block",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(4.0f, 6.0f)
            .sound(SoundType.AMETHYST)
            .lightLevel(state -> 9)
            .requiresCorrectToolForDrops()));

    // The mineral itself, found embedded in Void Deepslate — replaces void_ore as the
    // resource actually worth mining underground.
    public static final RegistryObject<Block> TEMPORALITE_ORE = BLOCKS.register("temporalite_ore",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(4.5f, 6.0f)
            .sound(SoundType.DEEPSLATE)
            .lightLevel(state -> 5)
            .requiresCorrectToolForDrops()));

    // Deepslate-hosted variant, matching vanilla's own stone-ore/deepslate-ore split
    // (diamond_ore vs deepslate_diamond_ore). Produced by the Ancient Research Device
    // when the host material was Void Deepslate rather than Void Stone -- see
    // AncientResearchDeviceBlockEntity#computeResult.
    public static final RegistryObject<Block> DEEPSLATE_TEMPORALITE_ORE = BLOCKS.register("deepslate_temporalite_ore",
        () -> new Block(BlockBehaviour.Properties.of()
            .strength(5.5f, 6.0f)
            .sound(SoundType.DEEPSLATE)
            .lightLevel(state -> 5)
            .requiresCorrectToolForDrops()));

    // The Temporal Forge itself — see block.TemporalForgeBlock for the BlockEntity-backed behaviour.
    public static final RegistryObject<Block> TEMPORAL_FORGE = BLOCKS.register("temporal_forge",
        com.timewarp.timewarp.block.TemporalForgeBlock::new);

    // ---- Rune System (four variants; see block.RuneCoreBlock javadoc for why one class covers all four) ----
    public static final RegistryObject<Block> RUNE_CORE_STABILITY = BLOCKS.register("rune_core_stability",
        () -> new com.timewarp.timewarp.block.RuneCoreBlock(0.9f, RelicShapes.RUNE_CORE_STABILITY));

    public static final RegistryObject<Block> RUNE_CORE_FLOW = BLOCKS.register("rune_core_flow",
        () -> new com.timewarp.timewarp.block.RuneCoreBlock(1.1f, RelicShapes.RUNE_CORE_FLOW));

    public static final RegistryObject<Block> RUNE_CORE_ECHO = BLOCKS.register("rune_core_echo",
        () -> new com.timewarp.timewarp.block.RuneCoreBlock(1.0f, RelicShapes.RUNE_CORE_ECHO));

    public static final RegistryObject<Block> RUNE_CORE_CONVERGENCE = BLOCKS.register("rune_core_convergence",
        () -> new com.timewarp.timewarp.block.RuneCoreBlock(0.75f, RelicShapes.RUNE_CORE_CONVERGENCE));

    public static final RegistryObject<Block> TEMPORAL_GATE_CORE = BLOCKS.register("temporal_gate_core",
        com.timewarp.timewarp.block.TemporalGateCoreBlock::new);

    // Retained for saved block IDs. In 3.0.0 active cores stop at the sealed response.
    public static final RegistryObject<Block> TEMPORAL_GATE = BLOCKS.register("temporal_gate",
        com.timewarp.timewarp.block.TemporalGateBlock::new);

    // ---- Ancient consoles and projector ----
    public static final RegistryObject<Block> ANCIENT_CONSOLE_1 = BLOCKS.register("ancient_console_1",
        () -> new com.timewarp.timewarp.block.AncientConsoleBlock(RelicShapes.CONSOLE_01));

    public static final RegistryObject<Block> ANCIENT_CONSOLE_2 = BLOCKS.register("ancient_console_2",
        () -> new com.timewarp.timewarp.block.AncientConsoleBlock(RelicShapes.CONSOLE_02));

    public static final RegistryObject<Block> ANCIENT_HOLOGRAM_PROJECTOR = BLOCKS.register("ancient_hologram_projector",
        com.timewarp.timewarp.block.HologramProjectorBlock::new);

    public static final RegistryObject<Block> ANCIENT_MODULE = BLOCKS.register("ancient_module",
        () -> new com.timewarp.timewarp.block.AncientConsoleBlock(RelicShapes.MODULE));

    public static final RegistryObject<Block> TEMPORAL_ENERGY_CELL = BLOCKS.register("temporal_energy_cell",
        com.timewarp.timewarp.block.TemporalEnergyCellBlock::new);

    // ---- Stairs & Slabs for the Void building-block families ----

    public static final RegistryObject<Block> VOID_STONE_STAIRS = BLOCKS.register("void_stone_stairs",
        () -> new net.minecraft.world.level.block.StairBlock(VOID_STONE.get()::defaultBlockState,
            BlockBehaviour.Properties.copy(VOID_STONE.get())));

    public static final RegistryObject<Block> VOID_STONE_SLAB = BLOCKS.register("void_stone_slab",
        () -> new net.minecraft.world.level.block.SlabBlock(
            BlockBehaviour.Properties.copy(VOID_STONE.get())));

    public static final RegistryObject<Block> VOID_COBBLESTONE_STAIRS = BLOCKS.register("void_cobblestone_stairs",
        () -> new net.minecraft.world.level.block.StairBlock(VOID_COBBLESTONE.get()::defaultBlockState,
            BlockBehaviour.Properties.copy(VOID_COBBLESTONE.get())));

    public static final RegistryObject<Block> VOID_COBBLESTONE_SLAB = BLOCKS.register("void_cobblestone_slab",
        () -> new net.minecraft.world.level.block.SlabBlock(
            BlockBehaviour.Properties.copy(VOID_COBBLESTONE.get())));

    public static final RegistryObject<Block> VOID_STONE_BRICKS_STAIRS = BLOCKS.register("void_stone_bricks_stairs",
        () -> new net.minecraft.world.level.block.StairBlock(VOID_STONE_BRICKS.get()::defaultBlockState,
            BlockBehaviour.Properties.copy(VOID_STONE_BRICKS.get())));

    public static final RegistryObject<Block> VOID_STONE_BRICKS_SLAB = BLOCKS.register("void_stone_bricks_slab",
        () -> new net.minecraft.world.level.block.SlabBlock(
            BlockBehaviour.Properties.copy(VOID_STONE_BRICKS.get())));

    public static final RegistryObject<Block> POLISHED_VOID_STONE_STAIRS = BLOCKS.register("polished_void_stone_stairs",
        () -> new net.minecraft.world.level.block.StairBlock(POLISHED_VOID_STONE.get()::defaultBlockState,
            BlockBehaviour.Properties.copy(POLISHED_VOID_STONE.get())));

    public static final RegistryObject<Block> POLISHED_VOID_STONE_SLAB = BLOCKS.register("polished_void_stone_slab",
        () -> new net.minecraft.world.level.block.SlabBlock(
            BlockBehaviour.Properties.copy(POLISHED_VOID_STONE.get())));

    public static final RegistryObject<Block> VOID_STONE_TILES_STAIRS = BLOCKS.register("void_stone_tiles_stairs",
        () -> new net.minecraft.world.level.block.StairBlock(VOID_STONE_TILES.get()::defaultBlockState,
            BlockBehaviour.Properties.copy(VOID_STONE_TILES.get())));

    public static final RegistryObject<Block> VOID_STONE_TILES_SLAB = BLOCKS.register("void_stone_tiles_slab",
        () -> new net.minecraft.world.level.block.SlabBlock(
            BlockBehaviour.Properties.copy(VOID_STONE_TILES.get())));

    public static final RegistryObject<Block> VOID_DEEPSLATE_STAIRS = BLOCKS.register("void_deepslate_stairs",
        () -> new net.minecraft.world.level.block.StairBlock(VOID_DEEPSLATE.get()::defaultBlockState,
            BlockBehaviour.Properties.copy(VOID_DEEPSLATE.get())));

    public static final RegistryObject<Block> VOID_DEEPSLATE_SLAB = BLOCKS.register("void_deepslate_slab",
        () -> new net.minecraft.world.level.block.SlabBlock(
            BlockBehaviour.Properties.copy(VOID_DEEPSLATE.get())));

    public static final RegistryObject<Block> VOID_DEEPSLATE_BRICKS_STAIRS = BLOCKS.register("void_deepslate_bricks_stairs",
        () -> new net.minecraft.world.level.block.StairBlock(VOID_DEEPSLATE_BRICKS.get()::defaultBlockState,
            BlockBehaviour.Properties.copy(VOID_DEEPSLATE_BRICKS.get())));

    public static final RegistryObject<Block> VOID_DEEPSLATE_BRICKS_SLAB = BLOCKS.register("void_deepslate_bricks_slab",
        () -> new net.minecraft.world.level.block.SlabBlock(
            BlockBehaviour.Properties.copy(VOID_DEEPSLATE_BRICKS.get())));

    public static final RegistryObject<Block> VOID_DEEPSLATE_TILES_STAIRS = BLOCKS.register("void_deepslate_tiles_stairs",
        () -> new net.minecraft.world.level.block.StairBlock(VOID_DEEPSLATE_TILES.get()::defaultBlockState,
            BlockBehaviour.Properties.copy(VOID_DEEPSLATE_TILES.get())));

    public static final RegistryObject<Block> VOID_DEEPSLATE_TILES_SLAB = BLOCKS.register("void_deepslate_tiles_slab",
        () -> new net.minecraft.world.level.block.SlabBlock(
            BlockBehaviour.Properties.copy(VOID_DEEPSLATE_TILES.get())));

    public static final RegistryObject<Block> POLISHED_VOID_DEEPSLATE_STAIRS = BLOCKS.register("polished_void_deepslate_stairs",
        () -> new net.minecraft.world.level.block.StairBlock(POLISHED_VOID_DEEPSLATE.get()::defaultBlockState,
            BlockBehaviour.Properties.copy(POLISHED_VOID_DEEPSLATE.get())));

    public static final RegistryObject<Block> POLISHED_VOID_DEEPSLATE_SLAB = BLOCKS.register("polished_void_deepslate_slab",
        () -> new net.minecraft.world.level.block.SlabBlock(
            BlockBehaviour.Properties.copy(POLISHED_VOID_DEEPSLATE.get())));

    public static final RegistryObject<Block> VOID_BRICKS_STAIRS = BLOCKS.register("void_bricks_stairs",
        () -> new net.minecraft.world.level.block.StairBlock(VOID_BRICKS.get()::defaultBlockState,
            BlockBehaviour.Properties.copy(VOID_BRICKS.get())));

    public static final RegistryObject<Block> VOID_BRICKS_SLAB = BLOCKS.register("void_bricks_slab",
        () -> new net.minecraft.world.level.block.SlabBlock(
            BlockBehaviour.Properties.copy(VOID_BRICKS.get())));

    // ---- Simple "legacy smithing" style machines ----
    public static final RegistryObject<Block> RUNE_RESEARCH_TABLE = BLOCKS.register("rune_research_table",
        () -> new com.timewarp.timewarp.block.SimpleMachineBlock(BlockBehaviour.Properties.of()
                .strength(4.0f, 6.0f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops().lightLevel(state -> 4).noOcclusion(),
            RelicShapes.RUNE_RESEARCH_TABLE,
            com.timewarp.timewarp.blockentity.RuneResearchTableBlockEntity::new));

    public static final RegistryObject<Block> CRYSTAL_RESONATOR = BLOCKS.register("crystal_resonator",
        () -> new com.timewarp.timewarp.block.SimpleMachineBlock(BlockBehaviour.Properties.of()
                .strength(4.0f, 6.0f).sound(SoundType.AMETHYST).requiresCorrectToolForDrops().lightLevel(state -> 6).noOcclusion(),
            RelicShapes.CRYSTAL_RESONATOR,
            com.timewarp.timewarp.blockentity.CrystalResonatorBlockEntity::new));

    public static final RegistryObject<Block> ANCIENT_RESEARCH_DEVICE = BLOCKS.register("ancient_research_device",
        () -> new com.timewarp.timewarp.block.SimpleMachineBlock(BlockBehaviour.Properties.of()
                .strength(4.0f, 6.0f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops().lightLevel(state -> 4).noOcclusion(),
            RelicShapes.ANCIENT_RESEARCH_DEVICE,
            com.timewarp.timewarp.blockentity.AncientResearchDeviceBlockEntity::new));

    public static final RegistryObject<Block> RUNE_ALTAR = BLOCKS.register("rune_altar",
        () -> new com.timewarp.timewarp.block.SimpleMachineBlock(BlockBehaviour.Properties.of()
                .strength(4.0f, 6.0f).sound(SoundType.AMETHYST).requiresCorrectToolForDrops().lightLevel(state -> 7).noOcclusion(),
            RelicShapes.RUNE_ALTAR,
            com.timewarp.timewarp.blockentity.RuneAltarBlockEntity::new));
}
