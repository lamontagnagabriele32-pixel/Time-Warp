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

/**
 * JEI category for the Temporal Forge. Three inputs instead of the two every other
 * machine in the mod uses, so it isn't a {@link SimpleMachineJeiCategory} — but it
 * still reuses the exact same slot-tile graphic (from its own texture) for visual
 * consistency with every other category in this plugin and with the machine's own
 * real GUI (see {@code TemporalForgeScreen}, which blits the identical region).
 */
public class TemporalForgeJeiCategory implements IRecipeCategory<TemporalForgeJeiRecipe> {

    public static final RecipeType<TemporalForgeJeiRecipe> TYPE =
            RecipeType.create(TimeWarp.MODID, "temporal_forge", TemporalForgeJeiRecipe.class);

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TimeWarp.MODID, "textures/gui/container/temporal_forge.png");

    private static final int WIDTH = 135;
    private static final int HEIGHT = 36;

    private final Component title;
    private final IDrawable icon;
    private final IDrawable background;
    private final IDrawable slotTile;

    public TemporalForgeJeiCategory(IGuiHelper guiHelper, Component title, net.minecraft.world.item.ItemStack iconStack) {
        this.title = title;
        this.icon = guiHelper.createDrawableItemStack(iconStack);
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.slotTile = guiHelper.createDrawable(TEXTURE, 7, 93, 18, 18);
    }

    @Override
    public RecipeType<TemporalForgeJeiRecipe> getRecipeType() {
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
    public void setRecipe(IRecipeLayoutBuilder builder, TemporalForgeJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 1, 9).addItemStack(recipe.temporalite());
        builder.addSlot(RecipeIngredientRole.INPUT, 20, 9).addItemStack(recipe.rune());
        builder.addSlot(RecipeIngredientRole.INPUT, 39, 9).addItemStack(recipe.armor());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 118, 9).addItemStack(recipe.result());
    }

    @Override
    public void draw(TemporalForgeJeiRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        slotTile.draw(guiGraphics, 0, 8);
        slotTile.draw(guiGraphics, 19, 8);
        slotTile.draw(guiGraphics, 38, 8);
        slotTile.draw(guiGraphics, 117, 8);
        guiGraphics.drawString(net.minecraft.client.Minecraft.getInstance().font, "->", 60, 13, 0xC9BCF2, false);
    }
}
