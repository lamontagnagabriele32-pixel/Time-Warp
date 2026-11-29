package com.timewarp.timewarp.compat.jei;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.enchantment.SpaceEnchantmentEvents;
import com.timewarp.timewarp.init.TimeWarpBlocks;
import com.timewarp.timewarp.init.TimeWarpItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * JEI integration for Time Warp. Only covers what JEI cannot already show on its own:
 * every plain {@code crafting_shaped}/{@code crafting_shapeless}/{@code smithing_transform}
 * recipe in data/timewarp/recipes/ — which is most of the mod's ~100 recipes, Scarlet
 * and Void gear included — is picked up by JEI automatically because those are real
 * Minecraft {@code Recipe} objects; nothing here duplicates that.
 * <p>
 * What genuinely needs a hand-built category: the four "Input + Material -> Output"
 * machines (Rune Research Table, Crystal Resonator, Ancient Research Device, Rune
 * Altar) and the Temporal Forge, because their result is computed in hardcoded Java
 * ({@code computeResult} / the Forge's own validation), not read from a data-driven
 * recipe JEI could discover by itself.
 * <p>
 * Loaded only if JEI is installed — {@code @JeiPlugin} is discovered by JEI itself via
 * its own annotation scan, and nothing else in this mod references these classes, so
 * their absence when JEI isn't present causes no error.
 */
@JeiPlugin
public class TimeWarpJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID = new ResourceLocation(TimeWarp.MODID, "jei_plugin");

    public static final RecipeType<SimpleMachineJeiRecipe> RUNE_RESEARCH_TABLE_TYPE =
            RecipeType.create(TimeWarp.MODID, "rune_research_table", SimpleMachineJeiRecipe.class);
    public static final RecipeType<SimpleMachineJeiRecipe> CRYSTAL_RESONATOR_TYPE =
            RecipeType.create(TimeWarp.MODID, "crystal_resonator", SimpleMachineJeiRecipe.class);
    public static final RecipeType<SimpleMachineJeiRecipe> ANCIENT_RESEARCH_DEVICE_TYPE =
            RecipeType.create(TimeWarp.MODID, "ancient_research_device", SimpleMachineJeiRecipe.class);
    public static final RecipeType<SimpleMachineJeiRecipe> RUNE_ALTAR_TYPE =
            RecipeType.create(TimeWarp.MODID, "rune_altar", SimpleMachineJeiRecipe.class);

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();

        registration.addRecipeCategories(
                new SimpleMachineJeiCategory(guiHelper, RUNE_RESEARCH_TABLE_TYPE,
                        Component.translatable("block.timewarp.rune_research_table"),
                        new ItemStack(TimeWarpBlocks.RUNE_RESEARCH_TABLE.get())),
                new SimpleMachineJeiCategory(guiHelper, CRYSTAL_RESONATOR_TYPE,
                        Component.translatable("block.timewarp.crystal_resonator"),
                        new ItemStack(TimeWarpBlocks.CRYSTAL_RESONATOR.get())),
                new SimpleMachineJeiCategory(guiHelper, ANCIENT_RESEARCH_DEVICE_TYPE,
                        Component.translatable("block.timewarp.ancient_research_device"),
                        new ItemStack(TimeWarpBlocks.ANCIENT_RESEARCH_DEVICE.get())),
                new SimpleMachineJeiCategory(guiHelper, RUNE_ALTAR_TYPE,
                        Component.translatable("block.timewarp.rune_altar"),
                        new ItemStack(TimeWarpBlocks.RUNE_ALTAR.get())),
                new TemporalForgeJeiCategory(guiHelper,
                        Component.translatable("block.timewarp.temporal_forge"),
                        new ItemStack(TimeWarpBlocks.TEMPORAL_FORGE.get())),
                new RandomRuneJeiCategory(guiHelper)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        // ---------------------------------------------------------------
        // Rune Research Table — matches RuneResearchTableBlockEntity#computeResult exactly.
        // ---------------------------------------------------------------
        registration.addRecipes(RUNE_RESEARCH_TABLE_TYPE, List.of(
                new SimpleMachineJeiRecipe(
                        new ItemStack(TimeWarpBlocks.VOID_DEEPSLATE.get()),
                        new ItemStack(TimeWarpItems.TEMPORAL_RUNE.get()),
                        new ItemStack(TimeWarpBlocks.RUNE_DEEPSLATE.get())),
                new SimpleMachineJeiRecipe(
                        new ItemStack(TimeWarpBlocks.ANCIENT_VOID_PILLAR.get()),
                        new ItemStack(TimeWarpItems.TEMPORAL_RUNE.get()),
                        new ItemStack(TimeWarpBlocks.ANCIENT_RUNE_PILLAR.get()))
        ));

        // ---------------------------------------------------------------
        // Crystal Resonator — matches CrystalResonatorBlockEntity#computeResult. Any
        // Memory Crystal works; 001 is shown as the representative example.
        // ---------------------------------------------------------------
        registration.addRecipes(CRYSTAL_RESONATOR_TYPE, List.of(
                new SimpleMachineJeiRecipe(
                        new ItemStack(TimeWarpItems.MEMORY_CRYSTAL_001.get()),
                        new ItemStack(TimeWarpItems.TEMPORALITE.get()),
                        new ItemStack(TimeWarpItems.TEMPORAL_RUNE.get()))
        ));

        // ---------------------------------------------------------------
        // Ancient Research Device — matches AncientResearchDeviceBlockEntity#computeResult.
        // ---------------------------------------------------------------
        registration.addRecipes(ANCIENT_RESEARCH_DEVICE_TYPE, List.of(
                new SimpleMachineJeiRecipe(
                        new ItemStack(TimeWarpBlocks.VOID_DEEPSLATE.get()),
                        new ItemStack(TimeWarpItems.TEMPORALITE.get(), com.timewarp.timewarp.blockentity.AncientResearchDeviceBlockEntity.TEMPORALITE_COST),
                        new ItemStack(TimeWarpBlocks.DEEPSLATE_TEMPORALITE_ORE.get())),
                new SimpleMachineJeiRecipe(
                        new ItemStack(TimeWarpBlocks.VOID_STONE.get()),
                        new ItemStack(TimeWarpItems.TEMPORALITE.get(), com.timewarp.timewarp.blockentity.AncientResearchDeviceBlockEntity.TEMPORALITE_COST),
                        new ItemStack(TimeWarpBlocks.TEMPORALITE_ORE.get()))
        ));

        // ---------------------------------------------------------------
        // Rune Altar: enchanted books show each level transition in a single slot.
        registration.addRecipes(RUNE_ALTAR_TYPE, buildRuneAltarExamples());

        // ---------------------------------------------------------------
        // Temporal Forge — matches TemporalForgeBlockEntity#canStartTemporalize /
        // #computeOutput. Any Rune Core and any armor piece work; Stability + a
        // Diamond Chestplate are shown as the representative example.
        // ---------------------------------------------------------------
        registration.addRecipes(TemporalForgeJeiCategory.TYPE, List.of(
                new TemporalForgeJeiRecipe(
                        new ItemStack(TimeWarpItems.TEMPORALITE.get()),
                        new ItemStack(TimeWarpBlocks.RUNE_CORE_STABILITY.get()),
                        new ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE),
                        buildTemporalizedExample())
        ));

        // ---------------------------------------------------------------
        // Random Rune (RandomRuneRecipe, a CustomRecipe -- see that class and
        // RandomRuneJeiCategory for why it needs its own category at all). Shown as
        // four separate entries, one per possible rune, rather than one entry with an
        // ambiguous output.
        // ---------------------------------------------------------------
        registration.addRecipes(RandomRuneJeiCategory.TYPE, List.of(
                new RandomRuneJeiRecipe(
                        new ItemStack(TimeWarpItems.TEMPORALITE.get()),
                        new ItemStack(TimeWarpBlocks.VOID_DEEPSLATE.get()),
                        new ItemStack(TimeWarpItems.RUNE_STABILITY.get())),
                new RandomRuneJeiRecipe(
                        new ItemStack(TimeWarpItems.TEMPORALITE.get()),
                        new ItemStack(TimeWarpBlocks.VOID_DEEPSLATE.get()),
                        new ItemStack(TimeWarpItems.RUNE_FLOW.get())),
                new RandomRuneJeiRecipe(
                        new ItemStack(TimeWarpItems.TEMPORALITE.get()),
                        new ItemStack(TimeWarpBlocks.VOID_DEEPSLATE.get()),
                        new ItemStack(TimeWarpItems.RUNE_ECHO.get())),
                new RandomRuneJeiRecipe(
                        new ItemStack(TimeWarpItems.TEMPORALITE.get()),
                        new ItemStack(TimeWarpBlocks.VOID_DEEPSLATE.get()),
                        new ItemStack(TimeWarpItems.RUNE_CONVERGENCE.get()))
        ));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(TimeWarpBlocks.RUNE_RESEARCH_TABLE.get()), RUNE_RESEARCH_TABLE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(TimeWarpBlocks.CRYSTAL_RESONATOR.get()), CRYSTAL_RESONATOR_TYPE);
        registration.addRecipeCatalyst(new ItemStack(TimeWarpBlocks.ANCIENT_RESEARCH_DEVICE.get()), ANCIENT_RESEARCH_DEVICE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(TimeWarpBlocks.RUNE_ALTAR.get()), RUNE_ALTAR_TYPE);
        registration.addRecipeCatalyst(new ItemStack(TimeWarpBlocks.TEMPORAL_FORGE.get()), TemporalForgeJeiCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(net.minecraft.world.item.Items.CRAFTING_TABLE), RandomRuneJeiCategory.TYPE);
    }

    // ===================================================================
    // Example-stack builders
    // ===================================================================

    private static List<SimpleMachineJeiRecipe> buildRuneAltarExamples() {
        Enchantment timeWarp = SpaceEnchantmentEvents.getTimeWarpEnchantment();
        int maxLevel = timeWarp != null ? timeWarp.getMaxLevel() : 5;

        List<SimpleMachineJeiRecipe> recipes = new java.util.ArrayList<>();
        for (int level = 1; level < maxLevel; level++) {
            ItemStack before = enchantedBook(timeWarp, level);
            ItemStack after = enchantedBook(timeWarp, level + 1);
            recipes.add(new SimpleMachineJeiRecipe(before, new ItemStack(TimeWarpItems.RUNE_STABILITY.get()), after));
        }
        return recipes;
    }

    /**
     * An Enchanted Book stack carrying Time Warp at the given level. Books use the
     * "StoredEnchantments" NBT tag rather than "Enchantments" -- {@link EnchantmentHelper#setEnchantments}
     * already branches to the correct one via {@code ItemStack#getEnchantmentTagName()},
     * so this needs no special-casing here.
     */
    private static ItemStack enchantedBook(Enchantment timeWarp, int level) {
        ItemStack book = new ItemStack(net.minecraft.world.item.Items.ENCHANTED_BOOK);
        if (timeWarp != null) {
            Map<Enchantment, Integer> map = new HashMap<>();
            map.put(timeWarp, level);
            EnchantmentHelper.setEnchantments(map, book);
        }
        return book;
    }

    private static ItemStack buildTemporalizedExample() {
        ItemStack result = new ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE);
        return com.timewarp.timewarp.blockentity.TemporalForgeBlockEntity.computeOutput(result);
    }
}
