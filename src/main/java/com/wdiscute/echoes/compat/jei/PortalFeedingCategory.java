package com.wdiscute.echoes.compat.jei;

import com.wdiscute.echoes.compat.LootLayout;
import com.wdiscute.echoes.compat.PortalFeedingDisplay;
import com.wdiscute.echoes.registry.ECBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class PortalFeedingCategory extends AbstractRecipeCategory<PortalFeedingDisplay>
{
    public PortalFeedingCategory(RecipeType<PortalFeedingDisplay> type, Component title, IDrawable icon)
    {
        super(type, title, icon, PortalFeedingDisplay.WIDTH, PortalFeedingDisplay.HEIGHT);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, PortalFeedingDisplay display, IFocusGroup focuses)
    {
        builder.addInputSlot(1, 1)
                .setStandardSlotBackground()
                .addItemStack(display.stack);

        //portal on the right
        builder.addSlot(RecipeIngredientRole.CATALYST, PortalFeedingDisplay.WIDTH - 17, 1)
                .setStandardSlotBackground()
                .addItemLike(ECBlocks.PORTAL);
    }

    @Override
    public void draw(PortalFeedingDisplay display, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY)
    {
        //time taken off next to the slot
        for (int i = 0; i < display.lines.size(); i++)
            guiGraphics.drawString(Minecraft.getInstance().font, display.lines.get(i), 22, 1 + LootLayout.LINE_HEIGHT * i, LootLayout.TEXT_COLOR, false);
    }
}
