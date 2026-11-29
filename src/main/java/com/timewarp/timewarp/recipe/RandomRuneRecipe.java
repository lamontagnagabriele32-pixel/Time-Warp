package com.timewarp.timewarp.recipe;

import com.timewarp.timewarp.init.TimeWarpBlocks;
import com.timewarp.timewarp.init.TimeWarpItems;
import com.timewarp.timewarp.init.TimeWarpRecipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Temporalite + Void Deepslate -> one of the four Runes, chosen at random. A plain
 * data-driven recipe can only ever produce one fixed result, so this is a real Java
 * recipe (the same mechanism vanilla uses for things like the firework star) rather
 * than a JSON shaped/shapeless recipe. The four Runes exist purely to feed the Rune
 * Altar's enchantment-upgrade process — they are not an ingredient for the Rune Core
 * blocks (those still just take plain Temporalite).
 */
public class RandomRuneRecipe extends CustomRecipe {

    public RandomRuneRecipe(net.minecraft.resources.ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        boolean hasTemporalite = false;
        boolean hasDeepslate = false;
        int otherItems = 0;

        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.is(TimeWarpItems.TEMPORALITE.get()) && !hasTemporalite) {
                hasTemporalite = true;
            } else if (stack.is(TimeWarpBlocks.VOID_DEEPSLATE.get().asItem()) && !hasDeepslate) {
                hasDeepslate = true;
            } else {
                otherItems++;
            }
        }
        return hasTemporalite && hasDeepslate && otherItems == 0;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registryAccess) {
        Item[] runes = {
                TimeWarpItems.RUNE_STABILITY.get(),
                TimeWarpItems.RUNE_FLOW.get(),
                TimeWarpItems.RUNE_ECHO.get(),
                TimeWarpItems.RUNE_CONVERGENCE.get()
        };
        RandomSource random = RandomSource.create();
        Item chosen = runes[random.nextInt(runes.length)];
        return new ItemStack(chosen);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return TimeWarpRecipes.RANDOM_RUNE_SERIALIZER.get();
    }
}
