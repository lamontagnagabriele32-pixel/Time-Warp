package com.timewarp.timewarp.compat.jei;

import net.minecraft.world.item.ItemStack;

/**
 * JEI-only data holder for {@code RandomRuneRecipe} (a real {@code CustomRecipe}, the
 * same mechanism vanilla uses for the firework star / armor dye). JEI does not show
 * CustomRecipe types automatically -- they have no fixed output to read, only a
 * matches()/assemble() pair -- so, same as the firework star gets its own JEI
 * category, this needs one too. Shown as four separate recipes, one per possible rune,
 * rather than one recipe with an ambiguous "could be any of these" output slot.
 */
public record RandomRuneJeiRecipe(ItemStack temporalite, ItemStack voidDeepslate, ItemStack possibleRune) {
}
