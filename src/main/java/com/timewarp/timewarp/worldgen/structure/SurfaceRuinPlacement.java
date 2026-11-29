package com.timewarp.timewarp.worldgen.structure;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Places the same pieces used by world generation while searching around the requested surface position. */
public final class SurfaceRuinPlacement {
    private static final int[] SEARCH_STEPS = {32, 64, 112, 176, 256, 384};
    private static final int SEARCH_RADIUS = SEARCH_STEPS[SEARCH_STEPS.length - 1];
    private static final SimpleCommandExceptionType WRONG_DIMENSION = new SimpleCommandExceptionType(
            Component.translatable("timewarp.command.place.overworld"));
    private static final DynamicCommandExceptionType NO_SITE = new DynamicCommandExceptionType(radius ->
            Component.translatable("timewarp.command.place.no_site", radius));

    private SurfaceRuinPlacement() {}

    public static int place(CommandSourceStack source, SurfaceRuinStructure ruin, BlockPos requested, String id)
            throws CommandSyntaxException {
        var level = source.getLevel();
        if (!level.dimension().equals(Level.OVERWORLD)) throw WRONG_DIMENSION.create();

        if (trySite(source, level, ruin, requested, id, Rotation.values().length)) return 1;
        for (int distance : SEARCH_STEPS) {
            int diagonal = (int) Math.round(distance / Math.sqrt(2));
            for (int[] offset : new int[][] {{distance, 0}, {-distance, 0}, {0, distance}, {0, -distance},
                    {diagonal, diagonal}, {diagonal, -diagonal}, {-diagonal, diagonal}, {-diagonal, -diagonal}}) {
                if (trySite(source, level, ruin, requested.offset(offset[0], 0, offset[1]), id, 2)) return 1;
            }
        }
        throw NO_SITE.create(SEARCH_RADIUS);
    }

    private static boolean trySite(CommandSourceStack source, ServerLevel level, SurfaceRuinStructure ruin,
                                   BlockPos position, String id, int rotations) {
        if (!level.getWorldBorder().isWithinBounds(position)) return false;
        var chunks = level.getChunkSource();
        var generator = chunks.getGenerator();
        var center = position.atY(0);
        var chunk = new ChunkPos(center);
        var context = new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(),
                chunks.randomState(), level.getStructureManager(), level.getSeed(), chunk, level, biome -> true);
        var initial = Rotation.getRandom(context.random());
        for (int attempt = 0; attempt < rotations; attempt++) {
            var rotation = initial.getRotated(Rotation.values()[attempt]);
            var site = ruin.fitForPlacement(context, center, rotation).orElse(null);
            if (site == null) continue;
            var start = new StructureStart(ruin, chunk, 0, site.getPiecesBuilder().build());
            if (!prepareSite(level, start)) continue;

            for (ChunkPos part : chunksFor(start.getBoundingBox())) {
                var clip = new BoundingBox(part.getMinBlockX(), level.getMinBuildHeight(), part.getMinBlockZ(),
                        part.getMaxBlockX(), level.getMaxBuildHeight() - 1, part.getMaxBlockZ());
                start.placeInChunk(level, level.structureManager(), generator, level.getRandom(), clip, part);
            }
            BlockPos actual = site.position();
            source.sendSuccess(() -> Component.translatable("timewarp.command.place.success",
                    id, actual.getX(), actual.getY(), actual.getZ()), true);
            return true;
        }
        return false;
    }

    private static boolean prepareSite(ServerLevel level, StructureStart prospective) {
        var box = prospective.getBoundingBox();
        var border = level.getWorldBorder();
        if (!border.isWithinBounds(box.minX(), box.minZ()) || !border.isWithinBounds(box.maxX(), box.maxZ())) return false;
        for (ChunkPos pos : chunksFor(box)) {
            var chunk = level.getChunk(pos.x, pos.z);
            if (chunk.getBlockEntities().keySet().stream().anyMatch(box::isInside)
                    || level.structureManager().startsForStructure(pos, structure -> true).stream()
                    .anyMatch(start -> start.getBoundingBox().intersects(box))) return false;
        }
        for (var piece : prospective.getPieces()) {
            if (piece instanceof SurfaceRuinPiece ruin && !ruin.hasClearSurface(level)) return false;
        }
        return true;
    }

    private static Iterable<ChunkPos> chunksFor(BoundingBox box) {
        return ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4),
                new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4)).toList();
    }
}
