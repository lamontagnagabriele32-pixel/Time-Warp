package com.timewarp.timewarp.worldgen.structure;

import com.timewarp.timewarp.TimeWarp;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Draws a subset of the registered landmarks and joins viable lots to one abandoned street. */
final class SurfaceVillageLayout {
    private static final int REQUIRED_HOMES = 2;
    private static final List<Lot> SIDE_LOTS = List.of(
            new Lot(-33, 30, Rotation.COUNTERCLOCKWISE_90), new Lot(33, 30, Rotation.CLOCKWISE_90),
            new Lot(-40, 53, Rotation.COUNTERCLOCKWISE_90), new Lot(40, 53, Rotation.CLOCKWISE_90),
            new Lot(-40, 76, Rotation.COUNTERCLOCKWISE_90), new Lot(40, 76, Rotation.CLOCKWISE_90));
    private static final List<Lot> LANDMARK_LOTS = List.of(new Lot(0, 79, Rotation.CLOCKWISE_180),
            new Lot(0, 64, Rotation.CLOCKWISE_180), new Lot(0, 91, Rotation.CLOCKWISE_180));
    private static final List<Lot> COMPACT_LANDMARK_LOTS = List.of(LANDMARK_LOTS.get(0), LANDMARK_LOTS.get(1),
            LANDMARK_LOTS.get(2), new Lot(-65, 54, Rotation.COUNTERCLOCKWISE_90), new Lot(65, 54, Rotation.CLOCKWISE_90),
            new Lot(0, 54, Rotation.CLOCKWISE_180), new Lot(0, 47, Rotation.CLOCKWISE_180),
            new Lot(-48, 27, Rotation.COUNTERCLOCKWISE_90), new Lot(48, 27, Rotation.CLOCKWISE_90));
    private static final List<Lot> COMPACT_LOTS = List.of(
            new Lot(-16, 16, Rotation.COUNTERCLOCKWISE_90), new Lot(16, 16, Rotation.CLOCKWISE_90),
            new Lot(-18, 27, Rotation.COUNTERCLOCKWISE_90), new Lot(18, 27, Rotation.CLOCKWISE_90),
            new Lot(-24, 37, Rotation.COUNTERCLOCKWISE_90), new Lot(24, 37, Rotation.CLOCKWISE_90));

    private SurfaceVillageLayout() {}

    static Optional<Structure.GenerationStub> generate(SurfaceRuinStructure nucleus, Structure.GenerationContext context,
                                                        BlockPos center, Rotation rotation) {
        var candidates = context.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var ordinary = new ArrayList<SurfaceRuinStructure>();
        var landmarks = new ArrayList<SurfaceRuinStructure>();
        for (var id : candidates.keySet().stream().sorted().toList()) {
            if (!id.getNamespace().equals(TimeWarp.MODID) || !(candidates.get(id) instanceof SurfaceRuinStructure ruin)
                    || ruin.isSettlement()) continue;
            if (id.getPath().equals("temporal_chamber") || id.getPath().equals("timewarp_temple")) landmarks.add(ruin);
            else ordinary.add(ruin);
        }

        var first = fit(nucleus, context, center, rotation, ordinary, landmarks, nucleus.templateId(), false);
        if (first.isPresent()) return first;
        var across = rotation.getRotated(Rotation.CLOCKWISE_90);
        var second = fit(nucleus, context, center, across, ordinary, landmarks, nucleus.templateId(), false);
        if (second.isPresent() || nucleus.compactTemplate().isEmpty()) return second;
        var compact = nucleus.compactTemplate().orElseThrow();
        // Try both sides of the available clearing, including the side facing uphill.
        for (var turn : Rotation.values()) {
            var village = fit(nucleus, context, center, rotation.getRotated(turn), ordinary, landmarks, compact, true);
            if (village.isPresent()) return village;
        }
        return Optional.empty();
    }

    private static Optional<Structure.GenerationStub> fit(
            SurfaceRuinStructure nucleus, Structure.GenerationContext context, BlockPos center, Rotation rotation,
            List<SurfaceRuinStructure> ordinary, List<SurfaceRuinStructure> landmarks,
            ResourceLocation nucleusPlan, boolean compact) {
        var core = nucleus.fit(context, center, rotation, nucleusPlan).orElse(null);
        if (core == null) return Optional.empty();

        var random = context.random();
        int limit = REQUIRED_HOMES + random.nextInt(compact ? 3 : 4);
        var homes = new ArrayList<SurfaceRuinStructure>();
        var available = new ArrayList<SurfaceRuinStructure>();
        for (var ruin : ordinary) {
            (isDwelling(ruin.templateId()) ? homes : available).add(ruin);
        }
        var pieces = new ArrayList<SurfaceRuinPiece>();
        var streets = new LinkedHashSet<BlockPos>();
        var occupiedLots = new LinkedHashSet<Lot>();
        pieces.add(core.piece());
        var spineEnd = offset(center, rotation, 0, compact ? 37 : 77);
        var spine = new Street(context, core.streetEntry(), spineEnd);

        BlockPos square = null;
        var lots = compact ? COMPACT_LOTS : SIDE_LOTS;
        for (var lot : lots) {
            if (occupiedLots.size() >= REQUIRED_HOMES) break;
            var junction = connectLot(context, center, rotation, lot, spine, homes, homes.size(), random,
                    pieces, streets);
            if (junction != null) {
                occupiedLots.add(lot);
                if (square == null) square = junction;
            }
        }
        if (occupiedLots.size() < REQUIRED_HOMES) return Optional.empty();
        for (var lot : lots) {
            if (occupiedLots.size() >= limit || available.isEmpty()) break;
            if (occupiedLots.contains(lot)) continue;
            if (connectLot(context, center, rotation, lot, spine, available, compact ? 6 : 3, random,
                    pieces, streets) != null) occupiedLots.add(lot);
        }
        streets.addAll(plaza(context, square, pieces));

        // A compact outpost can still lead to a monument when there is a separate
        // clearing at the end of its street. Most compact sites stay small.
        if (!landmarks.isEmpty() && (compact ? random.nextInt(4) == 0 : random.nextInt(3) != 0)) {
            var special = draw(landmarks, random);
            Street monumentStreet = compact ? null : spine;
            for (var lot : compact ? COMPACT_LANDMARK_LOTS : LANDMARK_LOTS) {
                var building = special.fit(context, offset(center, rotation, lot.x(), lot.z()),
                        rotation.getRotated(lot.doors())).orElse(null);
                if (building == null || overlaps(pieces, building.piece())) continue;
                var box = building.piece().getBoundingBox();
                if (streets.stream().anyMatch(road -> box.isInside(road.getX(), box.minY(), road.getZ()))) continue;
                if (monumentStreet == null) {
                    monumentStreet = new Street(context, core.streetEntry(), offset(center, rotation, 0, 77));
                }
                var junction = lot.x() == 0 ? building.streetEntry() : offset(center, rotation, 0, lot.z());
                var road = monumentStreet.route(junction);
                if (road.isEmpty()) continue;
                if (lot.x() != 0) {
                    var spur = new Street(context, junction, building.streetEntry()).route(building.streetEntry());
                    if (spur.isEmpty()) continue;
                    streets.addAll(spur.orElseThrow());
                }
                pieces.add(building.piece());
                streets.addAll(road.orElseThrow());
                break;
            }
        }
        core.piece().attachStreets(List.copyOf(streets));
        return Optional.of(new Structure.GenerationStub(core.anchor(), builder -> pieces.forEach(builder::addPiece)));
    }

    private static BlockPos connectLot(Structure.GenerationContext context, BlockPos center, Rotation rotation,
            Lot lot, Street spine, List<SurfaceRuinStructure> choices, int attempts, RandomSource random,
            List<SurfaceRuinPiece> pieces, LinkedHashSet<BlockPos> streets) {
        var junction = offset(center, rotation, 0, lot.z());
        var lane = spine.route(junction);
        if (lane.isEmpty()) return null;

        var options = new ArrayList<>(choices);
        for (int attempt = 0; attempt < attempts && !options.isEmpty(); attempt++) {
            var chosen = draw(options, random);
            options.remove(chosen);
            var building = chosen.fit(context, offset(center, rotation, lot.x(), lot.z()),
                    rotation.getRotated(lot.doors())).orElse(null);
            if (building == null || overlaps(pieces, building.piece())) continue;
            var laneToDoor = new Street(context, junction, building.streetEntry()).route(building.streetEntry());
            if (laneToDoor.isEmpty()) continue;
            pieces.add(building.piece());
            choices.remove(chosen);
            streets.addAll(lane.orElseThrow());
            streets.addAll(laneToDoor.orElseThrow());
            return junction;
        }
        return null;
    }

    private static boolean overlaps(List<SurfaceRuinPiece> placed, SurfaceRuinPiece candidate) {
        var box = candidate.getBoundingBox();
        for (var existing : placed) {
            var other = existing.getBoundingBox();
            if (box.minX() <= other.maxX() && box.maxX() >= other.minX()
                    && box.minZ() <= other.maxZ() && box.maxZ() >= other.minZ()) return true;
        }
        return false;
    }

    private static boolean isDwelling(ResourceLocation template) {
        return template.getNamespace().equals(TimeWarp.MODID)
                && (template.getPath().equals("void_village/house1") || template.getPath().equals("void_village/house2"));
    }

    private static List<BlockPos> plaza(Structure.GenerationContext context, BlockPos square,
                                       List<SurfaceRuinPiece> pieces) {
        int x = square.getX();
        int z = square.getZ();
        var area = new BoundingBox(x - 4, 0, z - 4, x + 4, 0, z + 4);
        var terrain = RuinSurfaceSurvey.measure(context, area);
        var biome = new MarchesFootprint(context);
        var paving = new LinkedHashSet<BlockPos>();
        var next = new ArrayDeque<BlockPos>();
        next.add(square.atY(terrain.height(x, z) - 1));
        while (!next.isEmpty()) {
            var current = next.removeFirst();
            if (!paving.add(current)) continue;
            for (var direction : Direction.Plane.HORIZONTAL) {
                var neighbor = current.relative(direction);
                int nx = neighbor.getX();
                int nz = neighbor.getZ();
                if (!area.isInside(nx, 0, nz)) continue;
                int ground = terrain.height(nx, nz);
                if (ground == RuinSurfaceSurvey.UNSUITABLE || Math.abs(ground - 1 - current.getY()) > 1
                        || !biome.contains(nx, ground - 1, nz)) continue;
                var tile = neighbor.atY(ground - 1);
                if (paving.contains(tile) || pieces.stream().anyMatch(piece -> {
                    var box = piece.getBoundingBox();
                    return box.isInside(nx, box.minY(), nz);
                })) continue;
                next.add(tile);
            }
        }
        return List.copyOf(paving);
    }

    private static SurfaceRuinStructure draw(List<SurfaceRuinStructure> choices, RandomSource random) {
        int roll = random.nextInt(choices.stream().mapToInt(SurfaceRuinStructure::moduleWeight).sum());
        for (var ruin : choices) {
            roll -= ruin.moduleWeight();
            if (roll < 0) return ruin;
        }
        throw new IllegalStateException("Empty settlement draw");
    }

    private static BlockPos offset(BlockPos center, Rotation rotation, int x, int z) {
        return center.offset(new BlockPos(x, 0, z).rotate(rotation));
    }

    private record Lot(int x, int z, Rotation doors) {}

    private static final class Street {
        private final BlockPos start;
        private final BoundingBox area;
        private final RuinSurfaceSurvey survey;
        private final MarchesFootprint biome;

        private Street(Structure.GenerationContext context, BlockPos start, BlockPos end) {
            this.start = start;
            area = new BoundingBox(Math.min(start.getX(), end.getX()) - 1, 0, Math.min(start.getZ(), end.getZ()) - 1,
                    Math.max(start.getX(), end.getX()) + 1, 0, Math.max(start.getZ(), end.getZ()) + 1);
            survey = RuinSurfaceSurvey.measure(context, area);
            biome = new MarchesFootprint(context);
        }

        private Optional<List<BlockPos>> route(BlockPos end) {
            if (start.getX() != end.getX() && start.getZ() != end.getZ()) return Optional.empty();
            int dx = Integer.compare(end.getX(), start.getX());
            int dz = Integer.compare(end.getZ(), start.getZ());
            int length = Math.abs(end.getX() - start.getX()) + Math.abs(end.getZ() - start.getZ());
            int previous = RuinSurfaceSurvey.UNSUITABLE;
            var road = new ArrayList<BlockPos>((length + 1) * 3);
            for (int i = 0; i <= length; i++) {
                int x = start.getX() + dx * i;
                int z = start.getZ() + dz * i;
                if (!area.isInside(x, 0, z)) return Optional.empty();
                int height = survey.height(x, z);
                if (height == RuinSurfaceSurvey.UNSUITABLE || !biome.contains(x, height - 1, z)
                        || (i > 0 && Math.abs(previous - height) > 1)) {
                    return Optional.empty();
                }
                previous = height;
                road.add(new BlockPos(x, height - 1, z));
                for (int side : new int[] {-1, 1}) {
                    int sideX = x + dz * side;
                    int sideZ = z + dx * side;
                    int edge = survey.height(sideX, sideZ);
                    if (edge != RuinSurfaceSurvey.UNSUITABLE && Math.abs(edge - height) <= 1
                            && biome.contains(sideX, edge - 1, sideZ)) {
                        road.add(new BlockPos(sideX, edge - 1, sideZ));
                    }
                }
            }
            return Optional.of(road);
        }
    }
}

