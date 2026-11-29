package com.timewarp.timewarp.init;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.blockentity.TemporalForgeBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class TimeWarpBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, TimeWarp.MODID);

    public static final RegistryObject<BlockEntityType<com.timewarp.timewarp.blockentity.AncientCacheBlockEntity>> ANCIENT_CACHE =
            BLOCK_ENTITIES.register("ancient_cache", () -> BlockEntityType.Builder.of(
                    com.timewarp.timewarp.blockentity.AncientCacheBlockEntity::new,
                    TimeWarpBlocks.ANCIENT_CACHE.get()).build(null));

    public static final RegistryObject<BlockEntityType<TemporalForgeBlockEntity>> TEMPORAL_FORGE =
            BLOCK_ENTITIES.register("temporal_forge", () -> BlockEntityType.Builder.of(
                    TemporalForgeBlockEntity::new,
                    TimeWarpBlocks.TEMPORAL_FORGE.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<com.timewarp.timewarp.blockentity.TemporalGateCoreBlockEntity>> TEMPORAL_GATE_CORE =
            BLOCK_ENTITIES.register("temporal_gate_core", () -> BlockEntityType.Builder.of(
                    com.timewarp.timewarp.blockentity.TemporalGateCoreBlockEntity::new,
                    TimeWarpBlocks.TEMPORAL_GATE_CORE.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<com.timewarp.timewarp.blockentity.TemporalGateBlockEntity>> TEMPORAL_GATE =
            BLOCK_ENTITIES.register("temporal_gate", () -> BlockEntityType.Builder.of(
                    com.timewarp.timewarp.blockentity.TemporalGateBlockEntity::new,
                    TimeWarpBlocks.TEMPORAL_GATE.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<com.timewarp.timewarp.blockentity.RuneResearchTableBlockEntity>> RUNE_RESEARCH_TABLE =
            BLOCK_ENTITIES.register("rune_research_table", () -> BlockEntityType.Builder.of(
                    com.timewarp.timewarp.blockentity.RuneResearchTableBlockEntity::new,
                    TimeWarpBlocks.RUNE_RESEARCH_TABLE.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<com.timewarp.timewarp.blockentity.CrystalResonatorBlockEntity>> CRYSTAL_RESONATOR =
            BLOCK_ENTITIES.register("crystal_resonator", () -> BlockEntityType.Builder.of(
                    com.timewarp.timewarp.blockentity.CrystalResonatorBlockEntity::new,
                    TimeWarpBlocks.CRYSTAL_RESONATOR.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<com.timewarp.timewarp.blockentity.AncientResearchDeviceBlockEntity>> ANCIENT_RESEARCH_DEVICE =
            BLOCK_ENTITIES.register("ancient_research_device", () -> BlockEntityType.Builder.of(
                    com.timewarp.timewarp.blockentity.AncientResearchDeviceBlockEntity::new,
                    TimeWarpBlocks.ANCIENT_RESEARCH_DEVICE.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<com.timewarp.timewarp.blockentity.RuneAltarBlockEntity>> RUNE_ALTAR =
            BLOCK_ENTITIES.register("rune_altar", () -> BlockEntityType.Builder.of(
                    com.timewarp.timewarp.blockentity.RuneAltarBlockEntity::new,
                    TimeWarpBlocks.RUNE_ALTAR.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<com.timewarp.timewarp.blockentity.TemporalEnergyCellBlockEntity>> TEMPORAL_ENERGY_CELL =
            BLOCK_ENTITIES.register("temporal_energy_cell", () -> BlockEntityType.Builder.of(
                    com.timewarp.timewarp.blockentity.TemporalEnergyCellBlockEntity::new,
                    TimeWarpBlocks.TEMPORAL_ENERGY_CELL.get()
            ).build(null));
}
