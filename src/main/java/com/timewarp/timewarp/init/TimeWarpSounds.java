package com.timewarp.timewarp.init;

import com.timewarp.timewarp.TimeWarp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Registered sound events for machines, runes, the Gate and Memory Crystals. */
public class TimeWarpSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, TimeWarp.MODID);

    private static RegistryObject<SoundEvent> register(String id) {
        return SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, id)));
    }

    // Forge
    public static final RegistryObject<SoundEvent> FORGE_START = register("forge.forge_start");
    public static final RegistryObject<SoundEvent> RUNE_ACTIVATE = register("forge.rune_activate");
    public static final RegistryObject<SoundEvent> ENERGY_CHARGE = register("forge.energy_charge");
    public static final RegistryObject<SoundEvent> RING_ROTATE = register("forge.ring_rotate");
    public static final RegistryObject<SoundEvent> CORE_CHARGE = register("forge.core_charge");
    public static final RegistryObject<SoundEvent> CONVERGENCE = register("forge.convergence");
    public static final RegistryObject<SoundEvent> MAXIMUM_POWER = register("forge.maximum_power");
    public static final RegistryObject<SoundEvent> TEMPORAL_PULSE = register("forge.temporal_pulse");
    public static final RegistryObject<SoundEvent> FORGE_COMPLETE = register("forge.forge_complete");

    // Runes (Rune Core — used starting next phase, registered now for completeness)
    public static final RegistryObject<SoundEvent> RUNE_HUM = register("runes.rune_hum");
    public static final RegistryObject<SoundEvent> RUNE_RESONANCE = register("runes.rune_resonance");

    // Gate (used starting the Gate phase)
    public static final RegistryObject<SoundEvent> GATE_POWER = register("gate.gate_power");
    public static final RegistryObject<SoundEvent> GATE_ACTIVATE = register("gate.gate_activate");
    public static final RegistryObject<SoundEvent> TEMPORAL_FRACTURE = register("gate.temporal_fracture");
    public static final RegistryObject<SoundEvent> GATE_AMBIENT = register("gate.gate_ambient");

    // Machines (used starting the machines phase)
    public static final RegistryObject<SoundEvent> MECHANICAL_CLICK = register("machines.mechanical_click");
    public static final RegistryObject<SoundEvent> MECHANICAL_HUM = register("machines.mechanical_hum");
    public static final RegistryObject<SoundEvent> MACHINE_ACTIVATE = register("machines.machine_activate");

    // Recordings (Memory Crystal) — one real voice-over file per crystal; the
    // click/static/interference beats are baked into the audio itself, not layered
    // on top in code.
    public static final RegistryObject<SoundEvent> RECORDING_001 = register("recordings.memory_crystal_001");
    public static final RegistryObject<SoundEvent> RECORDING_002 = register("recordings.memory_crystal_002");
    public static final RegistryObject<SoundEvent> RECORDING_003 = register("recordings.memory_crystal_003");
    public static final RegistryObject<SoundEvent> RECORDING_004 = register("recordings.memory_crystal_004");
    public static final RegistryObject<SoundEvent> RECORDING_005 = register("recordings.memory_crystal_005");
    public static final RegistryObject<SoundEvent> RECORDING_006 = register("recordings.memory_crystal_006");
    public static final RegistryObject<SoundEvent> RECORDING_007 = register("recordings.memory_crystal_007");

    public static SoundEvent recordingFor(int id) {
        return switch (id) {
            case 1 -> RECORDING_001.get();
            case 2 -> RECORDING_002.get();
            case 3 -> RECORDING_003.get();
            case 4 -> RECORDING_004.get();
            case 5 -> RECORDING_005.get();
            case 6 -> RECORDING_006.get();
            case 7 -> RECORDING_007.get();
            default -> RECORDING_001.get();
        };
    }
}
