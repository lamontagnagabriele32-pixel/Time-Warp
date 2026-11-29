package com.timewarp.timewarp.worldgen.structure;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.init.TimeWarpBlocks;
import com.timewarp.timewarp.init.TimeWarpStructures;
import com.timewarp.timewarp.worldgen.VoidMarches;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** The persisted transform is shared by all chunks. Each chunk only writes inside its own box. */
public final class SurfaceRuinPiece extends StructurePiece {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final ResourceLocation templateId;
    private final StructureTemplate template;
    private final Rotation rotation;
    private final int entranceFloor;
    private final int[] stairs;
    private int foundationLimit;
    private BlockPos origin;
    private List<BlockPos> streets = List.of();

    SurfaceRuinPiece(ResourceLocation templateId, StructureTemplate template, BlockPos origin,
                     Rotation rotation, int entranceFloor, BoundingBox box, int[] stairs) {
        super(TimeWarpStructures.SURFACE_RUIN_PIECE.get(), 0, box);
        this.templateId = templateId;
        this.template = template;
        this.origin = origin;
        this.rotation = rotation;
        this.entranceFloor = entranceFloor;
        this.stairs = stairs;
        foundationLimit = box.minY();
    }

    public SurfaceRuinPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(TimeWarpStructures.SURFACE_RUIN_PIECE.get(), tag);
        templateId = ResourceLocation.parse(tag.getString("Template"));
        template = context.structureTemplateManager().get(templateId).orElse(null);
        origin = new BlockPos(tag.getInt("OriginX"), tag.getInt("OriginY"), tag.getInt("OriginZ"));
        rotation = Rotation.valueOf(tag.getString("Rotation"));
        entranceFloor = tag.getInt("EntranceFloor");
        stairs = tag.getIntArray("Stairs");
        foundationLimit = tag.contains("FoundationLimit") ? tag.getInt("FoundationLimit") : getBoundingBox().minY();
        int[] savedStreet = tag.getIntArray("Street");
        var restored = new ArrayList<BlockPos>(savedStreet.length / 3);
        for (int i = 0; i + 2 < savedStreet.length; i += 3) {
            restored.add(new BlockPos(savedStreet[i], savedStreet[i + 1], savedStreet[i + 2]));
        }
        streets = List.copyOf(restored);
    }

    public BlockPos origin() {
        return origin;
    }

    public Rotation rotation() {
        return rotation;
    }

    public ResourceLocation templateId() {
        return templateId;
    }

    public List<BlockPos> streets() {
        return streets;
    }

    boolean hasClearSurface(ServerLevel level) {
        var size = template.getSize();
        var settings = new StructurePlaceSettings().setRotation(rotation)
                .setRotationPivot(new BlockPos(size.getX() / 2, 0, size.getZ() / 2));
        var footprint = template.getBoundingBox(settings, origin);
        var top = new BlockPos.MutableBlockPos();
        for (int x = footprint.minX(); x <= footprint.maxX(); x++) {
            for (int z = footprint.minZ(); z <= footprint.maxZ(); z++) {
                int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                top.set(x, height - 1, z);
                var state = level.getBlockState(top);
                if (!state.getFluidState().isEmpty()
                        || (height > origin.getY() + 1 && !state.is(BlockTags.LOGS))) return false;
            }
        }
        return true;
    }

    void attachStreets(List<BlockPos> worldPositions) {
        streets = List.copyOf(worldPositions);
        for (BlockPos pos : streets) {
            getBoundingBox().encapsulate(pos.below(4));
            getBoundingBox().encapsulate(pos);
        }
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Template", templateId.toString());
        tag.putInt("OriginX", origin.getX());
        tag.putInt("OriginY", origin.getY());
        tag.putInt("OriginZ", origin.getZ());
        tag.putString("Rotation", rotation.name());
        tag.putInt("EntranceFloor", entranceFloor);
        tag.putInt("FoundationLimit", foundationLimit);
        tag.putIntArray("Stairs", stairs);
        var encoded = new int[streets.size() * 3];
        int index = 0;
        for (BlockPos pos : streets) {
            encoded[index++] = pos.getX();
            encoded[index++] = pos.getY();
            encoded[index++] = pos.getZ();
        }
        tag.putIntArray("Street", encoded);
    }

    @Override
    public void move(int x, int y, int z) {
        super.move(x, y, z);
        origin = origin.offset(x, y, z);
        foundationLimit += y;
        streets = streets.stream().map(pos -> pos.offset(x, y, z)).toList();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot) {
        if (template == null) return;
        var size = template.getSize();
        var settings = new StructurePlaceSettings().setRotation(rotation).setKeepLiquids(false)
                .setRotationPivot(new BlockPos(size.getX() / 2, 0, size.getZ() / 2)).setBoundingBox(chunkBox);
        var footprint = template.getBoundingBox(settings, origin);
        var foundation = TimeWarpBlocks.VOID_STONE_BRICKS.get().defaultBlockState();

        // Finish floors first so the foundation follows their shape instead of filling the rectangle.
        if (footprint.intersects(chunkBox)) template.placeInWorld(level, origin, origin, settings, random, FLAGS);
        int y = origin.getY();
        for (int x = Math.max(chunkBox.minX(), footprint.minX()); x <= Math.min(chunkBox.maxX(), footprint.maxX()); x++) {
            for (int z = Math.max(chunkBox.minZ(), footprint.minZ()); z <= Math.min(chunkBox.maxZ(), footprint.maxZ()); z++) {
                var base = new BlockPos(x, y, z);
                var state = level.getBlockState(base);
                if (BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(TimeWarp.MODID)
                        || state.is(Blocks.SCULK) || state.is(Blocks.MAGMA_BLOCK)) {
                    // Bridge a carver cavity with spaced piers below the shallow footing.
                    boolean pier = Math.floorMod(x, 5) == 0 && Math.floorMod(z, 5) == 0;
                    int limit = pier ? Math.min(foundationLimit, Math.max(level.getMinBuildHeight(), y - 96))
                            : foundationLimit;
                    support(level, base, foundation, limit);
                }
            }
        }
        var stair = TimeWarpBlocks.VOID_DEEPSLATE_BRICKS_STAIRS.get().defaultBlockState()
                .setValue(StairBlock.FACING, rotation.rotate(Direction.NORTH));
        var randomState = level.getLevel().getChunkSource().randomState();
        for (int lane = -1; lane <= 1; lane++) {
            int count = stairs.length == 3 ? stairs[lane + 1] : SurfaceRuinStructure.APPROACH_LENGTH;
            for (int step = 1; step <= count; step++) {
                var local = new BlockPos(size.getX() / 2 + lane, entranceFloor - step + 1, size.getZ() - 1 + step);
                var pos = origin.offset(StructureTemplate.calculateRelativePosition(settings, local));
                if (!getBoundingBox().isInside(pos.getX(), origin.getY(), pos.getZ())) break;
                if (stairs.length != 3) {
                    int ground = generator.getBaseHeight(pos.getX(), pos.getZ(), Heightmap.Types.OCEAN_FLOOR_WG,
                            level, randomState);
                    if (ground > pos.getY()) break;
                }
                if (!chunkBox.isInside(pos)) continue;
                level.setBlock(pos, stair, FLAGS);
                support(level, pos, foundation, foundationLimit);
            }
        }
        for (BlockPos road : streets) {
            if (!chunkBox.isInside(road)) continue;
            var paving = switch (Math.floorMod(road.getX() * 13 + road.getZ() * 7, 9)) {
                case 0, 1 -> TimeWarpBlocks.CRACKED_VOID_DEEPSLATE_TILES.get().defaultBlockState();
                case 2 -> TimeWarpBlocks.POLISHED_VOID_DEEPSLATE.get().defaultBlockState();
                default -> TimeWarpBlocks.VOID_COBBLESTONE.get().defaultBlockState();
            };
            level.setBlock(road, paving, FLAGS);
            support(level, road, foundation, Math.max(level.getMinBuildHeight(), road.getY() - 4));
        }
    }

    private static void support(WorldGenLevel level, BlockPos base, BlockState foundation, int limit) {
        var cursor = base.below().mutable();
        while (cursor.getY() >= limit
                && level.getBiome(cursor).is(VoidMarches.BIOME)
                && !level.getBlockState(cursor).isFaceSturdy(level, cursor, Direction.UP)) {
            level.setBlock(cursor, foundation, FLAGS);
            cursor.move(Direction.DOWN);
        }
    }
}
