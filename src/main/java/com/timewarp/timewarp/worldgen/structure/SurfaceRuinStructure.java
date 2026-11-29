package com.timewarp.timewarp.worldgen.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.timewarp.timewarp.init.TimeWarpStructures;
import com.timewarp.timewarp.worldgen.VoidMarches;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** Fits one complete template and its entrance onto dry terrain before creating a start. */
public final class SurfaceRuinStructure extends Structure {
    public static final Codec<SurfaceRuinStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance),
            ResourceLocation.CODEC.fieldOf("template").forGetter(ruin -> ruin.templateId),
            Codec.intRange(0, 1).optionalFieldOf("entrance_floor", 0).forGetter(ruin -> ruin.entranceFloor),
            Codec.intRange(1, 8).fieldOf("max_relief").forGetter(ruin -> ruin.maxRelief),
            Codec.BOOL.optionalFieldOf("settlement", false).forGetter(ruin -> ruin.settlement),
            Codec.intRange(1, 10).optionalFieldOf("module_weight", 2).forGetter(ruin -> ruin.moduleWeight),
            ResourceLocation.CODEC.optionalFieldOf("compact_template").forGetter(ruin -> ruin.compactTemplate)
    ).apply(instance, SurfaceRuinStructure::new));

    static final int APPROACH_LENGTH = 9;
    private final boolean settlement;
    private final int moduleWeight;
    private final Optional<ResourceLocation> compactTemplate;

    private final ResourceLocation templateId;
    private final int entranceFloor;
    private final int maxRelief;

    public SurfaceRuinStructure(StructureSettings settings, ResourceLocation templateId, int entranceFloor, int maxRelief,
                                boolean settlement, int moduleWeight, Optional<ResourceLocation> compactTemplate) {
        super(settings);
        this.templateId = templateId;
        this.entranceFloor = entranceFloor;
        this.maxRelief = maxRelief;
        this.settlement = settlement;
        this.moduleWeight = moduleWeight;
        this.compactTemplate = compactTemplate;
    }

    public ResourceLocation templateId() {
        return templateId;
    }

    public Optional<ResourceLocation> compactTemplate() {
        return compactTemplate;
    }

    boolean isSettlement() {
        return settlement;
    }

    int moduleWeight() {
        return moduleWeight;
    }

    @Override
    public StructureType<?> type() {
        return TimeWarpStructures.SURFACE_RUIN.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        var center = context.chunkPos().getMiddleBlockPosition(0);
        var rotation = Rotation.getRandom(context.random());
        if (settlement) return SurfaceVillageLayout.generate(this, context, center, rotation);
        return fit(context, center, rotation).map(fit -> new GenerationStub(fit.anchor(), builder -> builder.addPiece(fit.piece())));
    }

    Optional<Fit> fit(GenerationContext context, BlockPos center, Rotation rotation) {
        return fit(context, center, rotation, templateId);
    }

    Optional<Fit> fit(GenerationContext context, BlockPos center, Rotation rotation, ResourceLocation plan) {
        return fit(context, center, rotation, plan, maxRelief);
    }

    private Optional<Fit> fit(GenerationContext context, BlockPos center, Rotation rotation, ResourceLocation plan,
                              int reliefLimit) {
        if (context.biomeSource().possibleBiomes().stream().noneMatch(biome -> biome.is(VoidMarches.BIOME))) return Optional.empty();
        var template = context.structureTemplateManager().get(plan).orElse(null);
        if (template == null) return Optional.empty();

        var size = template.getSize();
        if (size.getX() < 5 || size.getY() < 2 || size.getZ() < 5
                || Math.max(size.getX(), size.getZ()) > 64 || size.getY() > 48) return Optional.empty();

        int surface = surfaceHeight(context, center.getX(), center.getZ());
        var biome = new MarchesFootprint(context);
        if (!biome.contains(center.getX(), surface, center.getZ())) return Optional.empty();

        var pivot = new BlockPos(size.getX() / 2, 0, size.getZ() / 2);
        var settings = new StructurePlaceSettings().setRotation(rotation).setRotationPivot(pivot);
        var origin = center.subtract(pivot);
        var footprint = template.getBoundingBox(settings, origin);
        int floor = surface;
        int low = surface;
        // Nine native probes cheaply reject obvious ridges before the full shared-noise survey.
        for (int x : new int[] {footprint.minX(), center.getX(), footprint.maxX()}) {
            for (int z : new int[] {footprint.minZ(), center.getZ(), footprint.maxZ()}) {
                int height = x == center.getX() && z == center.getZ() ? surface : surfaceHeight(context, x, z);
                floor = Math.max(floor, height);
                low = Math.min(low, height);
                if (floor - low > reliefLimit) return Optional.empty();
            }
        }
        var surveyBox = template.getBoundingBox(settings, origin);
        int approachLength = Math.max(APPROACH_LENGTH, reliefLimit + entranceFloor + 2);
        var farApproach = new BlockPos(pivot.getX(), 0, size.getZ() - 1 + approachLength);
        surveyBox.encapsulate(origin.offset(StructureTemplate.calculateRelativePosition(settings, farApproach)));
        var survey = RuinSurfaceSurvey.measure(context, surveyBox);
        floor = Integer.MIN_VALUE;
        low = Integer.MAX_VALUE;
        for (int x = footprint.minX(); x <= footprint.maxX(); x++) {
            for (int z = footprint.minZ(); z <= footprint.maxZ(); z++) {
                int height = survey.height(x, z);
                if (height == RuinSurfaceSurvey.UNSUITABLE) return Optional.empty();
                floor = Math.max(floor, height);
                low = Math.min(low, height);
                if (floor - low > reliefLimit) return Optional.empty();
            }
        }
        if (low <= context.heightAccessor().getMinBuildHeight()
                || floor + size.getY() >= context.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        for (int x = footprint.minX(); x <= footprint.maxX(); x++) {
            for (int z = footprint.minZ(); z <= footprint.maxZ(); z++) {
                if (!biome.containsColumn(x, z, survey.height(x, z) - 1, floor + size.getY() - 1)) return Optional.empty();
            }
        }

        var placedOrigin = origin.above(floor);
        var box = template.getBoundingBox(settings, placedOrigin);
        int lowestFooting = low - 1;
        BlockPos streetEntry = placedOrigin;
        int[] stairs = new int[3];
        for (int lane = -1; lane <= 1; lane++) {
            boolean reachedGround = false;
            int previousGround = floor + entranceFloor;
            for (int step = 1; step <= approachLength; step++) {
                var local = new BlockPos(pivot.getX() + lane, entranceFloor - step + 1, size.getZ() - 1 + step);
                var pos = placedOrigin.offset(StructureTemplate.calculateRelativePosition(settings, local));
                int ground = survey.height(pos.getX(), pos.getZ());
                if (ground == Integer.MIN_VALUE || ground > floor + entranceFloor
                        || ground < low - 2 || (step > 1 && Math.abs(previousGround - ground) > 2)) return Optional.empty();
                if (!biome.containsColumn(pos.getX(), pos.getZ(), ground - 1, Math.max(ground, pos.getY()))) return Optional.empty();
                previousGround = ground;
                lowestFooting = Math.min(lowestFooting, ground - 1);
                box.encapsulate(pos.atY(Math.max(ground, pos.getY())));
                if (ground > pos.getY()) {
                    reachedGround = true;
                    stairs[lane + 1] = step - 1;
                    if (lane == 0) streetEntry = pos.atY(ground);
                    break;
                }
            }
            if (!reachedGround) return Optional.empty();
        }
        // Surface rules and carvers can leave a shallow gap below the noise height.
        int footingReserve = context.chunkGenerator() instanceof NoiseBasedChunkGenerator ? 4 : 0;
        int supportLimit = Math.max(context.heightAccessor().getMinBuildHeight(), lowestFooting - footingReserve);
        box.encapsulate(new BlockPos(box.minX(), supportLimit, box.minZ()));
        var anchor = center.atY(floor);
        var piece = new SurfaceRuinPiece(plan, template, placedOrigin, rotation, entranceFloor, box, stairs);
        return Optional.of(new Fit(piece, anchor, streetEntry));
    }

    private static int surfaceHeight(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
    }

    Optional<GenerationStub> fitForPlacement(GenerationContext context, BlockPos center, Rotation rotation) {
        if (settlement) return SurfaceVillageLayout.generate(this, context, center, rotation);
        return fit(context, center, rotation, templateId, Math.max(maxRelief, 14))
                .map(site -> new GenerationStub(site.anchor(), builder -> builder.addPiece(site.piece())));
    }

    record Fit(SurfaceRuinPiece piece, BlockPos anchor, BlockPos streetEntry) {}
}
