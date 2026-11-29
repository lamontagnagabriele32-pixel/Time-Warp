package com.timewarp.timewarp.compat.jei;

import net.minecraft.world.item.ItemStack;

/**
 * JEI-only data holder mirroring what {@code TemporalForgeBlockEntity.canStartTemporalize()}
 * actually requires: Temporalite + a Rune Core (any of the four) + an armor piece,
 * producing the "temporalized" armor. Not a real Minecraft recipe — the Forge's
 * process is a server-driven multi-stage animation, not a single-step craft, so this
 * is only ever the before/after JEI shows, not something the game itself reads.
 */
public record TemporalForgeJeiRecipe(ItemStack temporalite, ItemStack rune, ItemStack armor, ItemStack result) {
}
