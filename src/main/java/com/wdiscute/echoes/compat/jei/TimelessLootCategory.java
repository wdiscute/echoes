package com.wdiscute.echoes.compat.jei;

import com.wdiscute.echoes.compat.LootLayout;
import com.wdiscute.echoes.timeless.TimelessLootEntry;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Supplier;

public class TimelessLootCategory implements IRecipeCategory<TimelessLootDisplay>
{
    private final RecipeType<TimelessLootDisplay> type;
    private final Component title;
    private final IDrawable icon;

    //recipes currently shown, the category grows to fit the one with the most restriction lines
    private final Supplier<List<TimelessLootDisplay>> shown;

    public TimelessLootCategory(RecipeType<TimelessLootDisplay> type, Component title, IDrawable icon, Supplier<List<TimelessLootDisplay>> shown)
    {
        this.type = type;
        this.title = title;
        this.icon = icon;
        this.shown = shown;
    }

    @Override
    public RecipeType<TimelessLootDisplay> getRecipeType()
    {
        return type;
    }

    @Override
    public Component getTitle()
    {
        return title;
    }

    @Override
    public IDrawable getIcon()
    {
        return icon;
    }

    @Override
    public int getWidth()
    {
        return LootLayout.WIDTH;
    }

    @Override
    public int getHeight()
    {
        //jei sizes a whole category at once, so it's read again whenever the loot resyncs
        int maxLines = 0;
        for (TimelessLootDisplay display : shown.get())
            maxLines = Math.max(maxLines, display.restrictionLines.size());

        return LootLayout.getHeight(maxLines);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, TimelessLootDisplay display, IFocusGroup focuses)
    {
        builder.addOutputSlot(1, 1)
                .setStandardSlotBackground()
                .addItemStack(display.entry.stack().toStack());
    }

    @Override
    public void draw(TimelessLootDisplay display, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY)
    {
        Font font = Minecraft.getInstance().font;
        TimelessLootEntry entry = display.entry;

        //weight and timeless chance next to the slot
        guiGraphics.drawString(font, Component.translatable("echoes.jei.weight", entry.weight()), 22, 1, LootLayout.TEXT_COLOR, false);
        guiGraphics.drawString(font, Component.translatable("echoes.jei.timeless_chance", Math.round(entry.timelessChance() * 100)), 22, 11, LootLayout.SUBTLE_COLOR, false);

        //restrictions under it
        if (display.restrictionLines.isEmpty())
        {
            guiGraphics.drawString(font, Component.translatable("echoes.jei.no_restrictions"), 0, LootLayout.RESTRICTIONS_Y, LootLayout.SUBTLE_COLOR, false);
            return;
        }

        guiGraphics.drawString(font, Component.translatable("echoes.jei.restrictions"), 0, LootLayout.RESTRICTIONS_Y, LootLayout.TEXT_COLOR, false);

        for (int i = 0; i < display.restrictionLines.size(); i++)
            guiGraphics.drawString(font, display.restrictionLines.get(i), LootLayout.INDENT,
                    LootLayout.RESTRICTIONS_Y + LootLayout.LINE_HEIGHT * (i + 1), LootLayout.TEXT_COLOR, false);
    }
}
