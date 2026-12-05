package com.wdiscute.echoes.compat.jei;

import com.wdiscute.echoes.compat.BlacksmithDisplay;
import com.wdiscute.echoes.compat.BlacksmithLayout;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public class BlacksmithCategory extends AbstractRecipeCategory<BlacksmithDisplay>
{
    private final BlacksmithLayout layout;

    //jei categories have a fixed size, so the layout fits every recipe in the category
    public BlacksmithCategory(RecipeType<BlacksmithDisplay> type, Component title, IDrawable icon, BlacksmithLayout layout)
    {
        super(type, title, icon, layout.width, layout.height);
        this.layout = layout;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, BlacksmithDisplay display, IFocusGroup focuses)
    {
        //jei slot positions are the item, 1px inside the slot background
        if (display.upgradeFrom != null)
            builder.addInputSlot(layout.upgradeFromX + 1, layout.centerY + 1)
                    .setStandardSlotBackground()
                    .addItemStack(display.upgradeFrom);

        for (int i = 0; i < display.cost.size(); i++)
            builder.addInputSlot(layout.getCostX(i) + 1, layout.getCostY(i) + 1)
                    .setStandardSlotBackground()
                    .addItemStack(display.cost.get(i));

        builder.addOutputSlot(layout.outputX + 1, layout.centerY + 1)
                .setOutputSlotBackground()
                .addItemStack(display.output)
                .addRichTooltipCallback((view, tooltip) ->
                        tooltip.add(Component.translatable(display.rarity.toTranslationKeySimple()).withStyle(ChatFormatting.GRAY)));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, BlacksmithDisplay display, IFocusGroup focuses)
    {
        if (layout.isUpgrade)
            builder.addRecipePlusSign().setPosition(layout.plusX, (layout.height - BlacksmithLayout.PLUS_SIZE) / 2);

        builder.addRecipeArrow().setPosition(layout.arrowX, (layout.height - BlacksmithLayout.ARROW_HEIGHT) / 2);
    }
}
