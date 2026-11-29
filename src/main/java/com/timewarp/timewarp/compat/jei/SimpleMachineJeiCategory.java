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
 * One reusable JEI category for every "Input + Material -> Output" machine in the mod
 * (Rune Research Table, Crystal Resonator, Ancient Research Device, Rune Altar — the
 * same four that share {@code AbstractSimpleMachineBlockEntity} and
 * {@code SimpleMachineScreen} in-game). A separate instance is created per machine
 * (different {@link RecipeType}, title and icon each time) so JEI still lists them as
 * distinct categories, but the layout code — and, importantly, the actual slot
 * graphic — is written once.
 * <p>
 * The slot tile drawn here is the exact same 18x18 slot-frame region of the machine texture that
 * {@link com.timewarp.timewarp.client.screen.SimpleMachineScreen} blits for the real
 * in-game GUI, so the JEI popup and the actual machine screen use the same art instead
 * of JEI inventing its own look for something the player will see rendered differently
 * a moment later when they actually open the machine.
 */
public class SimpleMachineJeiCategory implements IRecipeCategory<SimpleMachineJeiRecipe> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TimeWarp.MODID, "textures/gui/container/rune_research_table.png");

    private static final int WIDTH = 95;
    private static final int HEIGHT = 36;

    private final RecipeType<SimpleMachineJeiRecipe> type;
    private final Component title;
    private final IDrawable icon;
    private final IDrawable background;
    private final IDrawable slotTile;

    public SimpleMachineJeiCategory(IGuiHelper guiHelper, RecipeType<SimpleMachineJeiRecipe> type,
                                     Component title, ItemStack iconStack) {
        this.type = type;
        this.title = title;
        this.icon = guiHelper.createDrawableItemStack(iconStack);
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        // Same source region as the real slot tile in SimpleMachineScreen.
        this.slotTile = guiHelper.createDrawable(TEXTURE, 7, 83, 18, 18);
    }

    @Override
    public RecipeType<SimpleMachineJeiRecipe> getRecipeType() {
        return type;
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
    public void setRecipe(IRecipeLayoutBuilder builder, SimpleMachineJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 1, 9).addItemStack(recipe.input());
        builder.addSlot(RecipeIngredientRole.INPUT, 20, 9).addItemStack(recipe.material());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 78, 9).addItemStack(recipe.result());
    }

    @Override
    public void draw(SimpleMachineJeiRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        slotTile.draw(guiGraphics, 0, 8);
        slotTile.draw(guiGraphics, 19, 8);
        slotTile.draw(guiGraphics, 77, 8);
        guiGraphics.drawString(net.minecraft.client.Minecraft.getInstance().font, "->", 43, 13, 0xC9BCF2, false);
    }
}
