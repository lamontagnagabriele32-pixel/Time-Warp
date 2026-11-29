package com.timewarp.timewarp.gametest;

import com.timewarp.timewarp.block.RuneCoreBlock;
import com.timewarp.timewarp.CooldownStorage;
import com.timewarp.timewarp.SnapshotStorage;
import com.timewarp.timewarp.block.HologramProjectorBlock;
import com.timewarp.timewarp.block.TemporalForgeBlock;
import com.timewarp.timewarp.blockentity.AncientCacheBlockEntity;
import com.timewarp.timewarp.blockentity.GateActivationState;
import com.timewarp.timewarp.blockentity.TemporalEnergyCellBlockEntity;
import com.timewarp.timewarp.blockentity.TemporalForgeBlockEntity;
import com.timewarp.timewarp.blockentity.TemporalGateCoreBlockEntity;
import com.timewarp.timewarp.init.TimeWarpBlocks;
import com.timewarp.timewarp.init.TimeWarpEnchantments;
import com.timewarp.timewarp.init.TimeWarpItems;
import com.timewarp.timewarp.init.TimeWarpMenus;
import com.timewarp.timewarp.init.VoidTerrainBlocks;
import com.timewarp.timewarp.network.PlayerActionAnimation;
import com.timewarp.timewarp.worldgen.structure.SurfaceRuinPiece;
import com.timewarp.timewarp.worldgen.structure.SurfaceRuinStructure;
import com.timewarp.timewarp.worldgen.VoidMarches;
import io.netty.buffer.Unpooled;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("timewarp")
@PrefixGameTestTemplate(false)
public class TemporalWorldTests {
    private static final BlockPos GATE = new BlockPos(21, 4, 28);
    private static final BlockPos[] SHRINES = {
            GATE.north(11), GATE.east(11), GATE.south(11), GATE.west(11)
    };

    @GameTest(template = "tests/workshop")
    public static void voidMineralsPreserveMiningDrops(GameTestHelper test) {
        var expected = List.of(Items.COAL, Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD,
                Items.REDSTONE, Items.LAPIS_LAZULI, Items.DIAMOND, Items.EMERALD);
        var pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        var silkPickaxe = pickaxe.copy();
        silkPickaxe.enchant(Enchantments.SILK_TOUCH, 1);
        var origin = test.absolutePos(BlockPos.ZERO);
        for (var mineral : VoidTerrainBlocks.Mineral.values()) {
            var ore = VoidTerrainBlocks.ore(mineral);
            var state = ore.defaultBlockState();
            var ordinary = Block.getDrops(state, test.getLevel(), origin, null, null, pickaxe);
            test.assertTrue(ordinary.size() == 1 && ordinary.get(0).is(expected.get(mineral.ordinal())),
                    "Incorrect ordinary mining drop for " + mineral);
            var silk = Block.getDrops(state, test.getLevel(), origin, null, null, silkPickaxe);
            test.assertTrue(silk.size() == 1 && silk.get(0).is(ore.asItem()), "Incorrect Silk Touch drop for " + mineral);
        }
        test.succeed();
    }

    @GameTest(template = "tests/workshop")
    public static void firstPlayerSaveCreatesStorage(GameTestHelper test) throws java.io.IOException {
        var directory = Files.createTempDirectory("timewarp-storage-test");
        var actor = UUID.fromString("00000000-0000-0000-0000-000000000022");
        var snapshot = new CompoundTag();
        snapshot.putString("type", "recall");
        try {
            var snapshots = new SnapshotStorage(directory.resolve("."));
            var cooldowns = new CooldownStorage(directory.resolve("."));
            test.assertTrue(snapshots.saveSnapshot("test-world", actor, 20, snapshot), "First snapshot could not be saved");
            test.assertTrue(snapshot.equals(snapshots.loadSnapshot("test-world", actor, 20)), "Snapshot did not round trip");
            test.assertTrue(cooldowns.saveCooldown("test-world", actor, 40, 20), "First cooldown could not be saved");
            var saved = cooldowns.loadCooldown("test-world", actor);
            test.assertTrue(saved != null && saved.getLong("CooldownEnd") == 40, "Cooldown did not round trip");
        } finally {
            try (var files = Files.walk(directory)) {
                for (var file : files.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(file);
            }
        }
        test.succeed();
    }

    @GameTest(template = "tests/workshop")
    public static void playerAnimationPacket(GameTestHelper test) {
        UUID actor = new UUID(12, 34);
        for (var action : PlayerActionAnimation.Action.values()) {
            assertAnimationPacket(test, new PlayerActionAnimation(154, actor, action, 0, false));
            assertAnimationPacket(test, new PlayerActionAnimation(154, actor, action, action.ticks - 1, false));
            assertAnimationPacket(test, new PlayerActionAnimation(154, actor, action, 0, true));
        }
        test.succeed();
    }

    private static void assertAnimationPacket(GameTestHelper test, PlayerActionAnimation sent) {
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            sent.encode(buffer);
            test.assertTrue(sent.equals(new PlayerActionAnimation(buffer)) && !buffer.isReadable(),
                    "Clientbound animation must preserve actor, action, elapsed time and cancellation");
        } finally {
            buffer.release();
        }
    }

    @GameTest(template = "temporal_chamber/chamber", timeoutTicks = 200)
    public static void chamberSeals(GameTestHelper test) {
        verifySealedChamber(test);
    }

    @GameTest(template = "temporal_chamber/chamber", rotationSteps = 1, timeoutTicks = 200)
    public static void rotatedChamberSeals(GameTestHelper test) {
        verifySealedChamber(test);
    }

    private static void verifySealedChamber(GameTestHelper test) {
        var level = test.getLevel();
        var gate = (TemporalGateCoreBlockEntity) test.getBlockEntity(GATE);
        test.assertTrue(gate.getActivationState() == GateActivationState.IDLE, "Gate begins idle");
        for (BlockPos relative : SHRINES) {
            BlockPos pos = test.absolutePos(relative);
            var state = level.getBlockState(pos);
            test.assertTrue(state.getBlock() instanceof RuneCoreBlock, "Expected a shrine at " + relative);
            ((RuneCoreBlock) state.getBlock()).activate(level, pos, state);
        }
        test.runAfterDelay(155, () -> {
            test.assertTrue(gate.getActivationState() == GateActivationState.SEALED, "All shrines must end in SEALED");
            test.assertTrue(!gate.isGateOpen(), "Gate must stay closed");
            test.assertBlockNotPresent(TimeWarpBlocks.TEMPORAL_GATE.get(), GATE.above(2));
            test.setBlock(SHRINES[0], Blocks.AIR);
        });
        test.runAfterDelay(185, () -> {
            test.assertTrue(gate.getPower() == 3, "Missing shrine must be detected");
            test.assertTrue(gate.getActivationState() == GateActivationState.IDLE, "Missing shrine must reset the sequence");
            test.succeed();
        });
    }

    @GameTest(template = "tests/workshop", timeoutTicks = 330)
    public static void forgeCraftsWithEnergyFromCell(GameTestHelper test) {
        var forge = (TemporalForgeBlockEntity) test.getBlockEntity(new BlockPos(1, 2, 1));
        var cell = (TemporalEnergyCellBlockEntity) test.getBlockEntity(new BlockPos(2, 2, 1));
        var inventory = forge.getInventory();
        inventory.setStackInSlot(TemporalForgeBlockEntity.SLOT_ARMOR, new ItemStack(Items.IRON_CHESTPLATE));
        inventory.setStackInSlot(TemporalForgeBlockEntity.SLOT_TEMPORALITE, new ItemStack(TimeWarpItems.TEMPORALITE.get()));
        inventory.setStackInSlot(TemporalForgeBlockEntity.SLOT_RUNE, new ItemStack(TimeWarpItems.RUNE_CORE_STABILITY_ITEM.get()));
        test.assertTrue(!forge.canStartTemporalize(), "Forge must require energy");
        test.assertTrue(cell.insertDirect(5000) == 5000, "Cell must accept the full charge");

        test.runAfterDelay(20, () -> {
            test.assertTrue(forge.canStartTemporalize(), "Charged Forge must accept armor and ingredients");
            forge.startTemporalize(test.getLevel());
            test.assertTrue(forge.getBlockState().getValue(TemporalForgeBlock.LIT), "A crafting Forge must light up");
            test.assertTrue(inventory.extractItem(TemporalForgeBlockEntity.SLOT_ARMOR, 1, false).isEmpty(),
                    "Armor must stay reserved while the Forge is active");
        });
        test.runAfterDelay(310, () -> {
            test.assertTrue(!forge.getBlockState().getValue(TemporalForgeBlock.LIT), "A finished Forge must go dark");
            var result = inventory.getStackInSlot(TemporalForgeBlockEntity.SLOT_OUTPUT);
            test.assertTrue(result.is(Items.IRON_CHESTPLATE), "Forge must return the armor");
            int enchantment = EnchantmentHelper.getItemEnchantmentLevel(TimeWarpEnchantments.TIME_WARP.get(), result);
            test.assertTrue(enchantment == 1, "Forge must imbue Time Warp I");
            var storage = forge.getCapability(ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
            test.assertTrue(storage.getEnergyStored() == 3000, "Forge must spend 2000 FE");
            test.assertTrue(inventory.getStackInSlot(TemporalForgeBlockEntity.SLOT_TEMPORALITE).isEmpty(),
                    "Temporalite must be consumed once");
            test.assertTrue(inventory.getStackInSlot(TemporalForgeBlockEntity.SLOT_RUNE).isEmpty(),
                    "Rune must be consumed once");
            test.succeed();
        });
    }

    @GameTest(template = "tests/workshop")
    public static void surfaceCatalogueLoadsAndProducesCompleteStarts(GameTestHelper test) {
        var level = test.getLevel();
        var registries = level.registryAccess();
        var structures = registries.registryOrThrow(Registries.STRUCTURE);
        var set = registries.registryOrThrow(Registries.STRUCTURE_SET)
                .get(ResourceLocation.parse("timewarp:surface_civilization"));
        test.assertTrue(set != null, "Missing surface structure set");
        var placement = (RandomSpreadStructurePlacement) set.placement();
        test.assertTrue(placement.spacing() == 18 && placement.separation() == 14, "Unexpected village spacing");
        test.assertTrue(set.structures().size() == 1
                && structures.getKey(set.structures().get(0).structure().value()).getPath().equals("void_village"),
                "The abandoned village must own the normal placement");
        var registered = structures.keySet().stream().filter(id -> id.getNamespace().equals("timewarp")).toList();
        test.assertTrue(registered.size() == 20, "Exactly 20 Time Warp structure IDs must load");

        var chunks = level.getChunkSource();
        var plains = registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS);
        var marches = registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(VoidMarches.BIOME);
        var settings = new FlatLevelGeneratorSettings(Optional.empty(), marches, List.of());
        settings.getLayersInfo().add(new FlatLayerInfo(1, Blocks.BEDROCK));
        settings.getLayersInfo().add(new FlatLayerInfo(2, Blocks.DIRT));
        settings.getLayersInfo().add(new FlatLayerInfo(1, Blocks.GRASS_BLOCK));
        settings.updateLayers();
        var generator = new FlatLevelSource(settings);
        var rejected = List.of(plains, registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.FOREST),
                registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.DESERT),
                registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.JAGGED_PEAKS),
                registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.OCEAN),
                registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.NETHER_WASTES),
                registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.THE_END),
                registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(com.timewarp.timewarp.world.VoidBiome.VOID_CAVES))
                .stream().map(biome -> new FlatLevelSource(settings.withBiomeAndLayers(settings.getLayersInfo(), Optional.empty(), biome))).toList();
        var chunk = new ChunkPos(0, 0);
        var center = chunk.getMiddleBlockPosition(0);
        int naturalHeight = generator.getBaseHeight(center.getX(), center.getZ(),
                Heightmap.Types.WORLD_SURFACE_WG, level, chunks.randomState());
        var templates = new HashSet<ResourceLocation>();
        for (var id : registered) {
            var ruin = (SurfaceRuinStructure) structures.get(id);
            test.assertTrue(templates.add(ruin.templateId()), "Duplicate template for " + id);
            test.assertTrue(ruin.biomes().size() == 1 && ruin.biomes().contains(marches), "Only the Void Marches are valid for " + id);
            for (var outside : rejected) {
                var forbidden = ruin.generate(registries, outside, outside.getBiomeSource(), chunks.randomState(),
                        level.getStructureManager(), level.getSeed(), chunk, 0, level, biome -> true);
                test.assertTrue(!forbidden.isValid(), "Structure enabled outside the Void Marches: " + id);
            }
            if (!id.getPath().equals("void_village")) {
                var start = ruin.generate(registries, generator, generator.getBiomeSource(), chunks.randomState(),
                        level.getStructureManager(), level.getSeed(), chunk, 0, level, biome -> true);
                test.assertTrue(start.isValid() && start.getPieces().size() == 1, "Template could not place for " + id);
                var piece = (SurfaceRuinPiece) start.getPieces().get(0);
                test.assertTrue(piece.origin().getY() == naturalHeight, "Test floor misses the surface for " + id);
                test.assertTrue(piece.getBoundingBox().minY() == naturalHeight - 1, "Detached footing for " + id);
            }

            var template = level.getStructureManager().getOrCreate(ruin.templateId());
            var source = template.save(new CompoundTag());
            var palette = source.getList("palette", Tag.TAG_COMPOUND);
            var states = source.getList("blocks", Tag.TAG_COMPOUND);
            int custom = 0;
            int solid = 0;
            for (int i = 0; i < states.size(); i++) {
                var block = palette.getCompound(states.getCompound(i).getInt("state")).getString("Name");
                if (block.startsWith("timewarp:")) custom++;
                if (!block.equals("minecraft:air")) solid++;
                test.assertTrue(!block.equals("timewarp:temporal_gate") && !block.contains("minecraft:deepslate"),
                        "Forbidden material in " + id);
            }
            test.assertTrue(solid > 100 && custom * 10 >= solid * 9, "Insufficient custom construction in " + id);
            var caches = template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), TimeWarpBlocks.ANCIENT_CACHE.get());
            test.assertTrue(!caches.isEmpty() && caches.stream().allMatch(cache ->
                    cache.nbt() != null && cache.nbt().getString("LootTable").startsWith("timewarp:chests/")),
                    "Missing themed caches in " + id);
            if (Set.of("void_village/house1", "void_village/house2").contains(id.getPath())) {
                var bed = id.getPath().endsWith("1") ? Blocks.CYAN_BED : Blocks.GRAY_BED;
                var halves = template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), bed);
                test.assertTrue(halves.size() == 2 && halves.stream().map(part -> part.state()
                                .getValue(net.minecraft.world.level.block.BedBlock.PART)).distinct().count() == 2,
                        "A dwelling must contain a complete bed: " + id);
                test.assertTrue(!template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(),
                                TimeWarpBlocks.VOID_DEEPSLATE_TILES_STAIRS.get()).isEmpty(),
                        "A dwelling must have a tiled roof: " + id);
            }
        }
        var village = structures.get(ResourceLocation.parse("timewarp:void_village"));
        var compactId = ((SurfaceRuinStructure) village).compactTemplate().orElseThrow();
        var compact = level.getStructureManager().getOrCreate(compactId);
        test.assertTrue(compact.getSize().getX() == 15 && compact.getSize().getZ() == 13,
                "A distinct compact nucleus must be available on narrow sites");
        test.assertTrue(!compact.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(),
                TimeWarpBlocks.ANCIENT_CACHE.get()).isEmpty(), "The compact nucleus must have an ancient cache");
        var province = new HashSet<ResourceLocation>();
        var compositions = new HashSet<java.util.Set<ResourceLocation>>();
        for (int sample = 0; sample < 128 && province.size() < 20; sample++) {
            var site = new ChunkPos(sample * 25, -sample * 13);
            var start = village.generate(registries, generator, generator.getBiomeSource(), chunks.randomState(),
                    level.getStructureManager(), level.getSeed() + sample, site, 0, level, biome -> true);
            test.assertTrue(start.isValid(), "Village variant could not assemble");
            var layout = new HashSet<ResourceLocation>();
            for (var part : start.getPieces()) {
                var piece = (SurfaceRuinPiece) part;
                test.assertTrue(layout.add(piece.templateId()), "Village has duplicated buildings");
            }
            for (int i = 1; i < start.getPieces().size(); i++) {
                for (int j = 1; j < i; j++) {
                    test.assertTrue(!start.getPieces().get(i).getBoundingBox().intersects(start.getPieces().get(j).getBoundingBox()),
                            "Neighbouring lots must stay clear");
                }
            }
            var core = (SurfaceRuinPiece) start.getPieces().get(0);
            test.assertTrue(core.streets().size() > 25, "Village has no shared streets");
            test.assertTrue(layout.stream().map(ResourceLocation::getPath).collect(java.util.stream.Collectors.toSet())
                            .containsAll(Set.of("void_village/house1", "void_village/house2")),
                    "The village must include both homes");
            test.assertTrue(layout.size() >= 3 && layout.size() <= 7, "Unexpected village size");
            compositions.add(java.util.Set.copyOf(layout));
            province.addAll(layout);
        }
        test.assertTrue(compositions.size() > 4 && province.equals(templates), "Village draws missed modules " +
                templates.stream().filter(template -> !province.contains(template)).toList());
        test.succeed();
    }

    @GameTest(template = "tests/workshop")
    public static void directionalRelicsTurnWithTemplates(GameTestHelper test) {
        var north = net.minecraft.core.Direction.NORTH;
        var east = net.minecraft.core.Direction.EAST;
        var clockwise = net.minecraft.world.level.block.Rotation.CLOCKWISE_90;
        var facing = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
        for (var block : List.of(TimeWarpBlocks.TEMPORAL_FORGE.get(), TimeWarpBlocks.ANCIENT_CONSOLE_1.get(),
                TimeWarpBlocks.ANCIENT_CONSOLE_2.get(), TimeWarpBlocks.ANCIENT_MODULE.get(),
                TimeWarpBlocks.ANCIENT_HOLOGRAM_PROJECTOR.get(), TimeWarpBlocks.VOID_ARCH.get())) {
            var state = block.defaultBlockState().setValue(facing, north);
            test.assertTrue(state.rotate(clockwise).getValue(facing) == east,
                    "Template rotation must turn " + block.getDescriptionId());
        }
        test.succeed();
    }

    @GameTest(template = "tests/workshop")
    public static void relicCollisionMatchesSelection(GameTestHelper test) {
        var level = test.getLevel();
        var pos = BlockPos.ZERO;
        var arch = TimeWarpBlocks.VOID_ARCH.get().defaultBlockState();
        var east = arch.rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90);
        var northShape = arch.getCollisionShape(level, pos);
        var eastShape = east.getCollisionShape(level, pos);
        test.assertTrue(inside(northShape, 0.5, 0.1, 0.1) && !inside(northShape, 0.5, 0.1, 0.8)
                && inside(eastShape, 0.9, 0.1, 0.5) && !inside(eastShape, 0.1, 0.1, 0.5),
                "Both the solid arch foot and the opening must rotate");
        var mirrored = east.mirror(net.minecraft.world.level.block.Mirror.FRONT_BACK).getCollisionShape(level, pos);
        test.assertTrue(inside(mirrored, 0.1, 0.1, 0.5) && !inside(mirrored, 0.9, 0.1, 0.5),
                "The mirrored arch must move its solid foot to the opposite side");

        for (var block : List.of(TimeWarpBlocks.ANCIENT_CONSOLE_1.get(), TimeWarpBlocks.ANCIENT_CONSOLE_2.get(),
                TimeWarpBlocks.ANCIENT_MODULE.get(), TimeWarpBlocks.ANCIENT_HOLOGRAM_PROJECTOR.get(),
                TimeWarpBlocks.TEMPORAL_FORGE.get(), TimeWarpBlocks.ANCIENT_CACHE.get(),
                TimeWarpBlocks.TEMPORAL_CRYSTAL_CLUSTER.get())) {
            var state = block.defaultBlockState();
            var shape = state.getCollisionShape(level, pos);
            var bounds = shape.bounds();
            test.assertTrue(bounds.minX >= 0 && bounds.minY >= 0 && bounds.minZ >= 0
                    && bounds.maxX <= 1 && bounds.maxY <= 1 && bounds.maxZ <= 1,
                    "Physical geometry must fit in the block cell for " + block.getDescriptionId());
            test.assertTrue(!Shapes.joinIsNotEmpty(shape, state.getShape(level, pos), BooleanOp.NOT_SAME)
                    && Shapes.joinIsNotEmpty(Shapes.block(), shape, BooleanOp.ONLY_FIRST),
                    "Outline and collision must follow " + block.getDescriptionId());
        }

        var runes = List.of(TimeWarpBlocks.RUNE_CORE_STABILITY.get(), TimeWarpBlocks.RUNE_CORE_FLOW.get(),
                TimeWarpBlocks.RUNE_CORE_ECHO.get(), TimeWarpBlocks.RUNE_CORE_CONVERGENCE.get());
        for (int i = 0; i < runes.size(); i++) {
            var state = runes.get(i).defaultBlockState();
            var crown = state.getCollisionShape(level, pos);
            test.assertTrue(!Shapes.joinIsNotEmpty(crown, state.setValue(RuneCoreBlock.ACTIVE, true)
                    .getCollisionShape(level, pos), BooleanOp.NOT_SAME), "Activating a rune must keep its hitbox");
            for (int j = 0; j < i; j++) {
                test.assertTrue(Shapes.joinIsNotEmpty(crown, runes.get(j).defaultBlockState()
                        .getCollisionShape(level, pos), BooleanOp.NOT_SAME), "Rune profiles must differ");
            }
        }
        test.succeed();
    }

    @GameTest(template = "tests/workshop", timeoutTicks = 500)
    public static void projectorPlaybackLightsWithoutBlocking(GameTestHelper test) {
        var pos = new BlockPos(3, 2, 3);
        var absolute = test.absolutePos(pos);
        var level = test.getLevel();
        test.setBlock(pos, TimeWarpBlocks.ANCIENT_HOLOGRAM_PROJECTOR.get());
        var player = test.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TimeWarpItems.MEMORY_CRYSTAL_001.get()));
        var idle = level.getBlockState(absolute);
        test.useBlock(pos, player);
        var active = level.getBlockState(absolute);
        test.assertTrue(active.getValue(HologramProjectorBlock.ACTIVE) && active.getLightEmission() > idle.getLightEmission()
                && HologramProjectorBlock.getUnlockedMask(player) == 1, "Playback must archive and light the projector");
        test.assertTrue(!Shapes.joinIsNotEmpty(active.getCollisionShape(level, absolute),
                idle.getCollisionShape(level, absolute), BooleanOp.NOT_SAME), "Hologram light has no collision");
        test.runAfterDelay(com.timewarp.timewarp.item.MemoryCrystalItem.playbackTicks(1) + 2, () -> {
            test.assertTrue(!level.getBlockState(absolute).getValue(HologramProjectorBlock.ACTIVE),
                    "Projection must end after its scheduled playback");
            test.succeed();
        });
    }

    private static boolean inside(VoxelShape shape, double x, double y, double z) {
        return shape.toAabbs().stream().anyMatch(box -> box.contains(x, y, z));
    }

    @GameTest(template = "tests/workshop")
    public static void workshopMachinesConsumeTheirInputs(GameTestHelper test) {
        var pos = new BlockPos(3, 2, 3);
        var temporalite = TimeWarpItems.TEMPORALITE.get();
        var armor = new ItemStack(Items.IRON_CHESTPLATE);
        armor.enchant(TimeWarpEnchantments.TIME_WARP.get(), 1);
        var altarOutput = checkMachine(test, pos, TimeWarpBlocks.RUNE_ALTAR.get(), armor,
                new ItemStack(TimeWarpItems.RUNE_STABILITY.get()), Items.IRON_CHESTPLATE);
        test.assertTrue(EnchantmentHelper.getItemEnchantmentLevel(TimeWarpEnchantments.TIME_WARP.get(), altarOutput) == 2,
                "Altar must raise Time Warp I to II");
        checkMachine(test, pos, TimeWarpBlocks.RUNE_RESEARCH_TABLE.get(),
                new ItemStack(TimeWarpBlocks.VOID_DEEPSLATE.get()), new ItemStack(TimeWarpItems.TEMPORAL_RUNE.get()),
                TimeWarpBlocks.RUNE_DEEPSLATE.get().asItem());
        checkMachine(test, pos, TimeWarpBlocks.ANCIENT_RESEARCH_DEVICE.get(),
                new ItemStack(TimeWarpBlocks.VOID_DEEPSLATE.get()), new ItemStack(temporalite, 4),
                TimeWarpBlocks.DEEPSLATE_TEMPORALITE_ORE.get().asItem());
        var crystal = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                net.minecraft.resources.ResourceLocation.parse("timewarp:memory_crystal_001"));
        checkMachine(test, pos, TimeWarpBlocks.CRYSTAL_RESONATOR.get(), new ItemStack(crystal),
                new ItemStack(temporalite), TimeWarpItems.TEMPORAL_RUNE.get());
        test.succeed();
    }

    private static ItemStack checkMachine(GameTestHelper test, BlockPos pos,
                                          net.minecraft.world.level.block.Block block, ItemStack input,
                                          ItemStack material, net.minecraft.world.item.Item outputItem) {
        test.setBlock(pos, block);
        var machine = (com.timewarp.timewarp.blockentity.AbstractSimpleMachineBlockEntity) test.getBlockEntity(pos);
        var inventory = machine.getInventory();
        inventory.setStackInSlot(0, input);
        inventory.setStackInSlot(1, material);
        var automation = machine.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(IllegalStateException::new);
        test.assertTrue(automation.getSlots() == 2, "Automation must expose only the ingredient slots");
        var result = inventory.getStackInSlot(2).copy();
        test.assertTrue(result.is(outputItem), "Unexpected output for " + block.getDescriptionId());
        machine.consumeIngredients();
        test.assertTrue(inventory.getStackInSlot(0).isEmpty() && inventory.getStackInSlot(1).isEmpty()
                && inventory.getStackInSlot(2).isEmpty(), "Craft must consume ingredients and clear its preview");
        return result;
    }

    @GameTest(template = "timewarp-temple")
    public static void templeHasProgressionLoot(GameTestHelper test) {
        var chest = (AncientCacheBlockEntity) test.getBlockEntity(new BlockPos(18, 6, 6));
        var nbt = chest.saveWithoutMetadata();
        test.assertTrue(nbt.getString("LootTable").equals("timewarp:chests/sanctuary"), "Temple has sanctuary loot");
        boolean templateFound = false;
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            if (chest.getItem(slot).is(TimeWarpItems.VOID_UPGRADE_SMITHING_TEMPLATE.get())) templateFound = true;
        }
        test.assertTrue(templateFound, "The cache must resolve the guaranteed progression template");
        var player = test.makeMockSurvivalPlayer();
        var menu = chest.createMenu(1, player.getInventory(), player);
        test.assertTrue(menu != null && menu.getType() == TimeWarpMenus.ANCIENT_CACHE.get()
                && menu.slots.size() == 63, "The cache must open with its registered 27-slot menu");
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            if (!chest.getItem(slot).is(TimeWarpItems.VOID_UPGRADE_SMITHING_TEMPLATE.get())) continue;
            test.assertTrue(menu.quickMoveStack(player, slot).is(TimeWarpItems.VOID_UPGRADE_SMITHING_TEMPLATE.get())
                    && chest.getItem(slot).isEmpty(), "The cache menu must transfer the progression item");
            break;
        }
        test.succeed();
    }

    @GameTest(template = "void_village/village_combined")
    public static void outpostHasAnArchive(GameTestHelper test) {
        test.assertBlockPresent(TimeWarpBlocks.ANCIENT_HOLOGRAM_PROJECTOR.get(), new BlockPos(31, 6, 4));
        var chest = (AncientCacheBlockEntity) test.getBlockEntity(new BlockPos(29, 6, 2));
        test.assertTrue(chest.saveWithoutMetadata().getString("LootTable").equals("timewarp:chests/archive"), "Archive has memory loot");
        test.succeed();
    }
}
