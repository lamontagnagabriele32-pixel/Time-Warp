package com.timewarp.timewarp.init;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.recipe.RandomRuneRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class TimeWarpRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, TimeWarp.MODID);

    public static final RegistryObject<RecipeSerializer<RandomRuneRecipe>> RANDOM_RUNE_SERIALIZER =
            RECIPE_SERIALIZERS.register("random_rune", () -> new SimpleCraftingRecipeSerializer<>(RandomRuneRecipe::new));
}
