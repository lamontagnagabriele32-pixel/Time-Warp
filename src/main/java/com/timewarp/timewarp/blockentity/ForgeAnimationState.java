package com.timewarp.timewarp.blockentity;

/**
 * The Temporal Forge's animation state machine, exactly as specified for the
 * 3.0.0 update. Server-authoritative: the BlockEntity advances through these
 * states on the server tick and syncs the current state + progress to nearby
 * clients, which use it purely for rendering/sound/particles.
 * <p>
 * Each state has a fixed duration in ticks (20 ticks = 1 second). IDLE has no
 * duration — the Forge simply stays there until a Temporalize request starts
 * the sequence at CHARGING.
 */
public enum ForgeAnimationState {
    IDLE(0),
    CHARGING(20),
    RUNE_1(15),
    RUNE_2(15),
    RUNE_3(15),
    RUNE_4(15),
    CORE_CHARGE(20),
    ENERGY_CHANNELS(20),
    INNER_RING(20),
    OUTER_RING(20),
    CONVERGENCE(20),
    MAXIMUM_POWER(15),
    TEMPORAL_PULSE(10),
    COMPLETED(20);

    private final int durationTicks;

    ForgeAnimationState(int durationTicks) {
        this.durationTicks = durationTicks;
    }

    public int getDurationTicks() {
        return durationTicks;
    }

    public boolean isActive() {
        return this != IDLE;
    }

    /** The state that follows this one once its duration elapses. Wraps COMPLETED -> IDLE. */
    public ForgeAnimationState next() {
        ForgeAnimationState[] values = values();
        int nextOrdinal = (this.ordinal() + 1) % values.length;
        return values[nextOrdinal];
    }

    public static ForgeAnimationState byId(int id) {
        ForgeAnimationState[] values = values();
        if (id < 0 || id >= values.length) return IDLE;
        return values[id];
    }

    // -----------------------------------------------------------------
    // Client-side display helper
    // -----------------------------------------------------------------

    /**
     * Translation key for this state's human-readable label. All keys already exist
     * in lang/en_us.json and lang/it_it.json (added alongside the state machine
     * itself) but were, until now, never actually referenced from a screen — see
     * TemporalForgeScreen, which renders this next to the progress bar per spec
     * section 17 ("the GUI must show at least: state, progression...").
     */
    public String getTranslationKey() {
        return "gui.timewarp.temporal_forge.state." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
