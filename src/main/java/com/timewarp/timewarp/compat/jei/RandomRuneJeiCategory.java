package com.timewarp.timewarp.compat.jei;

import com.timewarp.timewarp.TimeWarp;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * JEI category for {@link RandomRuneJeiRecipe}. Uses the crafting_table_void.png GUI
 * texture, with slot positions measured directly from that texture's own pixels (the
 * same way {@code SimpleMachineJeiCategory} measured legacy_smithing.png) rather than
 * guessed: in the source texture the 3x3 grid's first slot box sits at (29,16) with
 * 18px spacing, and the output slot is visually LARGER there than a normal slot --
 * 26x26 instead of 18x18, border at (119,30), its 16x16 icon centered 5px in on every
 * side. Everything below is re-based so that first input box sits at local (0,0),
 * i.e. real-texture-position minus (29,16).
 * <p>
 * The recipe only requires one Temporalite and one Void Deepslate somewhere in the
 * grid (see RandomRuneRecipe#matches) -- shown in two fixed slots purely as one valid
 * example layout, not a literal position requirement.
 */
public class RandomRuneJeiCategory implements IRecipeCategory<RandomRuneJeiRecipe> {

    public static final RecipeType<RandomRuneJeiRecipe> TYPE =
            RecipeType.create(TimeWarp.MODID, "random_rune", RandomRuneJeiRecipe.class);

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TimeWarp.MODID, "textures/gui/container/crafting_table_void.png");

    private static final int WIDTH = 116;
    private static final int HEIGHT = 54;

    // Local-space layout constants (see class javadoc for how these were derived).
    private static final int GRID_ORIGIN_X = 0;
    private static final int GRID_ORIGIN_Y = 0;
    private static final int OUTPUT_BOX_X = 90;
    private static final int OUTPUT_BOX_Y = 14;
    private static final int OUTPUT_BOX_SIZE = 26;
    private static final int OUTPUT_ICON_INSET = 5; // (26 - 16) / 2

    private final Component title;
    private final IDrawable icon;
    private final IDrawable background;
    private final IDrawable inputSlotTile;
    private final IDrawable outputSlotTile;

    public RandomRuneJeiCategory(IGuiHelper guiHelper) {
        this.title = Component.translatable("jei.timewarp.category.random_rune");
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(net.minecraft.world.item.Items.CRAFTING_TABLE));
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        // Cropped straight from the real texture at its real coordinates -- only the
        // DRAWING positions below are re-based to local space, not the crop source.
        this.inputSlotTile = guiHelper.createDrawable(TEXTURE, 29, 16, 18, 18);
        this.outputSlotTile = guiHelper.createDrawable(TEXTURE, 119, 30, OUTPUT_BOX_SIZE, OUTPUT_BOX_SIZE);
    }

    @Override
    public RecipeType<RandomRuneJeiRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RandomRuneJeiRecipe recipe, IFocusGroup focuses) {
        // Icon positions = box position + 1 (18x18 boxes) or + OUTPUT_ICON_INSET (output box).
        builder.addSlot(RecipeIngredientRole.INPUT, GRID_ORIGIN_X + 1, GRID_ORIGIN_Y + 1)
                .addItemStack(recipe.voidDeepslate());
        builder.addSlot(RecipeIngredientRole.INPUT, GRID_ORIGIN_X + 19, GRID_ORIGIN_Y + 19)
                .addItemStack(recipe.temporalite());
        builder.addSlot(RecipeIngredientRole.OUTPUT,
                        OUTPUT_BOX_X + OUTPUT_ICON_INSET, OUTPUT_BOX_Y + OUTPUT_ICON_INSET)
                .addItemStack(recipe.possibleRune());
    }

    @Override
    public void draw(RandomRuneJeiRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                inputSlotTile.draw(guiGraphics, GRID_ORIGIN_X + col * 18, GRID_ORIGIN_Y + row * 18);
            }
        }
        outputSlotTile.draw(guiGraphics, OUTPUT_BOX_X, OUTPUT_BOX_Y);
    }
}
