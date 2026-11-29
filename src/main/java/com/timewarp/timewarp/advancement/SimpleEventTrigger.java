package com.timewarp.timewarp.advancement;

import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * A parameterless criterion trigger: "something Time Warp-specific just happened to this
 * player". One class, several named instances, so advancements can be data-driven
 * without a trigger class per event.
 */
public class SimpleEventTrigger extends SimpleCriterionTrigger<SimpleEventTrigger.TriggerInstance> {

    public static final SimpleEventTrigger RUNE_ACTIVATED = new SimpleEventTrigger("timewarp:rune_activated");
    public static final SimpleEventTrigger ALL_RUNES_ACTIVATED = new SimpleEventTrigger("timewarp:all_runes_activated");
    public static final SimpleEventTrigger FORGE_COMPLETED = new SimpleEventTrigger("timewarp:forge_completed");
    public static final SimpleEventTrigger GATE_SEALED_RESPONSE = new SimpleEventTrigger("timewarp:gate_sealed_response");
    public static final SimpleEventTrigger CHAMBER_DISCOVERED = new SimpleEventTrigger("timewarp:chamber_discovered");

    private final ResourceLocation id;

    private SimpleEventTrigger(String id) {
        this.id = new ResourceLocation(id);
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext ctx) {
        return new TriggerInstance(id, player);
    }

    /** Fire the trigger for one player (server side only). */
    public void trigger(ServerPlayer player) {
        trigger(player, inst -> true);
    }

    /** Registers all instances; call once from common setup (enqueueWork). */
    public static void register() {
        CriteriaTriggers.register(RUNE_ACTIVATED);
        CriteriaTriggers.register(ALL_RUNES_ACTIVATED);
        CriteriaTriggers.register(FORGE_COMPLETED);
        CriteriaTriggers.register(GATE_SEALED_RESPONSE);
        CriteriaTriggers.register(CHAMBER_DISCOVERED);
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        public TriggerInstance(ResourceLocation id, ContextAwarePredicate player) {
            super(id, player);
        }
    }
}
