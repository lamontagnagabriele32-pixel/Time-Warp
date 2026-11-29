package com.timewarp.timewarp.init;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.worldgen.structure.SurfaceRuinPiece;
import com.timewarp.timewarp.worldgen.structure.SurfaceRuinStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class TimeWarpStructures {
    private static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, TimeWarp.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, TimeWarp.MODID);

    public static final RegistryObject<StructureType<SurfaceRuinStructure>> SURFACE_RUIN =
            TYPES.register("surface_ruin", () -> () -> SurfaceRuinStructure.CODEC);
    public static final RegistryObject<StructurePieceType> SURFACE_RUIN_PIECE =
            PIECES.register("surface_ruin", () -> SurfaceRuinPiece::new);

    private TimeWarpStructures() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }
}
