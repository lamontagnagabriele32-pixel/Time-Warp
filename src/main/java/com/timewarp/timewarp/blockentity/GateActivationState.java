package com.timewarp.timewarp.blockentity;

import java.util.Locale;

/**
 * The Temporal Gate Core's activation sequence, matching the 10 narrative beats in
 * spec section 19 ("GATE ACTIVATION") almost one-to-one. This replaces the previous
 * behaviour where the Gate simply appeared the instant a 4th Rune Core lit up — that
 * was a correct *trigger condition* but not a real "activation process": nothing
 * played out over time, there was no way to see the Fracture form, and the four
 * Rune types never got their individual moment (spec: "1. STABILITY reagisce. 2.
 * FLOW reagisce. 3. ECHO reagisce. 4. CONVERGENCE reagisce.").
 * <p>
 * Server-authoritative, exactly like {@link ForgeAnimationState}: the Core advances
 * through these on its own tick and syncs state + progress to nearby clients purely
 * for rendering/sound/particles, never the other way around.
 */
public enum GateActivationState {

    // -----------------------------------------------------------------
    // Idle / holding
    // -----------------------------------------------------------------

    /** No Gate exists. Waiting for all four Rune Cores to be active at once. */
    IDLE(0),

    // -----------------------------------------------------------------
    // Steps 1-4: each Rune Core type reacts in a fixed order
    // -----------------------------------------------------------------

    STABILITY_REACT(15),
    FLOW_REACT(15),
    ECHO_REACT(15),
    CONVERGENCE_REACT(15),

    // -----------------------------------------------------------------
    // Steps 5-7: energy leaves the runes, crosses the chamber, charges the Core
    // -----------------------------------------------------------------

    ENERGY_CROSSING(30),
    CORE_CHARGING(25),

    // -----------------------------------------------------------------
    // Steps 8-10: the Fracture itself appears, grows, then settles
    // -----------------------------------------------------------------

    FRACTURE_APPEARING(20),
    FRACTURE_EXPANDING(40),
    FRACTURE_STABLE(0), // holds indefinitely while power stays at 4

    // -----------------------------------------------------------------
    // Reverse sequence: played when power drops below 4 while stable
    // -----------------------------------------------------------------

    FRACTURE_COLLAPSING(30),

    // -----------------------------------------------------------------
    // 3.0.0 scope: the Gate is NOT opened yet. After charging, the Core
    // "answers" and then holds here. 4.0.0 flips GATE_OPENING_ENABLED.
    // -----------------------------------------------------------------

    SEALED(0);

    /** 3.0.0: false -> the sequence ends in SEALED and no Fracture ever appears. */
    public static final boolean GATE_OPENING_ENABLED = false;

    private final int durationTicks;

    GateActivationState(int durationTicks) {
        this.durationTicks = durationTicks;
    }

    public int getDurationTicks() {
        return durationTicks;
    }

    /** True from the moment the Fracture block should physically exist in the world. */
    public boolean gateBlockShouldExist() {
        return this == FRACTURE_APPEARING || this == FRACTURE_EXPANDING
                || this == FRACTURE_STABLE || this == FRACTURE_COLLAPSING;
    }

    public GateActivationState next() {
        return switch (this) {
            case IDLE -> STABILITY_REACT;
            case STABILITY_REACT -> FLOW_REACT;
            case FLOW_REACT -> ECHO_REACT;
            case ECHO_REACT -> CONVERGENCE_REACT;
            case CONVERGENCE_REACT -> ENERGY_CROSSING;
            case ENERGY_CROSSING -> CORE_CHARGING;
            case CORE_CHARGING -> FRACTURE_APPEARING;
            case FRACTURE_APPEARING -> FRACTURE_EXPANDING;
            case FRACTURE_EXPANDING, FRACTURE_STABLE -> FRACTURE_STABLE; // holds here
            case FRACTURE_COLLAPSING -> IDLE;
            case SEALED -> SEALED;
        };
    }

    public static GateActivationState byId(int id) {
        GateActivationState[] values = values();
        if (id < 0 || id >= values.length) return IDLE;
        return values[id];
    }

    public String getTranslationKey() {
        return "gui.timewarp.gate.state." + name().toLowerCase(Locale.ROOT);
    }
}
