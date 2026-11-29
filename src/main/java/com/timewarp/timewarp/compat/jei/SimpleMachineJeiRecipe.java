package com.timewarp.timewarp.compat.jei;

import net.minecraft.world.item.ItemStack;

/**
 * A plain data holder for JEI, not a Minecraft {@code Recipe}. The four machines this
 * covers (Rune Research Table, Crystal Resonator, Ancient Research Device, Rune Altar)
 * compute their output in hardcoded Java ({@code computeResult} in each
 * BlockEntity subclass), not from a data-driven recipe JEI could discover on its own —
 * so this is the bridge: one of these per (input, material, result) combination the
 * machine actually accepts, built by hand in {@link TimeWarpJeiPlugin} to match what
 * each BlockEntity's computeResult really does.
 */
public record SimpleMachineJeiRecipe(ItemStack input, ItemStack material, ItemStack result) {
}
