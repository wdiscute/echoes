package com.wdiscute.echoes.compat.jei;

import com.wdiscute.echoes.restrictions.Restriction;
import com.wdiscute.echoes.timeless.TimelessLootEntry;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;

import java.util.ArrayList;
import java.util.List;

public class TimelessLootCategory extends AbstractRecipeCategory<TimelessLootDisplay>
{
    private static final int WIDTH = 160;
    private static final int LINE_HEIGHT = 10;
    private static final int RESTRICTIONS_Y = 26;
    private static final int MAX_RESTRICTION_LINES = 4;
    private static final int HEIGHT = RESTRICTIONS_Y + LINE_HEIGHT * (MAX_RESTRICTION_LINES + 1);

    private static final int TEXT_COLOR = 0xFF404040;
    private static final int SUBTLE_COLOR = 0xFF808080;

    public TimelessLootCategory(RecipeType<TimelessLootDisplay> type, Component title, IDrawable icon)
    {
        super(type, title, icon, WIDTH, HEIGHT);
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

        //rarity and weight next to the slot
        guiGraphics.drawString(font, Component.translatable(entry.rarity().toTranslationKeySimple()), 22, 2, TEXT_COLOR, false);
        guiGraphics.drawString(font, Component.translatable("echoes.jei.weight", entry.weight()), 22, 12, SUBTLE_COLOR, false);

        //restrictions under it
        List<Component> lines = getRestrictionLines(entry);
        if (lines.isEmpty())
        {
            guiGraphics.drawString(font, Component.translatable("echoes.jei.no_restrictions"), 0, RESTRICTIONS_Y, SUBTLE_COLOR, false);
            return;
        }

        guiGraphics.drawString(font, Component.translatable("echoes.jei.restrictions"), 0, RESTRICTIONS_Y, TEXT_COLOR, false);

        for (int i = 0; i < lines.size(); i++)
        {
            int y = RESTRICTIONS_Y + LINE_HEIGHT * (i + 1);

            //last visible line turns into a counter if there's more than fits
            if (i == MAX_RESTRICTION_LINES - 1 && lines.size() > MAX_RESTRICTION_LINES)
            {
                Component more = Component.translatable("echoes.jei.more", lines.size() - i);
                guiGraphics.drawString(font, more, 4, y, SUBTLE_COLOR, false);
                break;
            }

            drawTrimmed(guiGraphics, font, Component.literal("- ").append(lines.get(i)), 4, y, WIDTH - 4);
        }
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, TimelessLootDisplay display, IRecipeSlotsView recipeSlotsView, double mouseX, double mouseY)
    {
        //full restriction list, since long ones get trimmed
        if (mouseY >= RESTRICTIONS_Y)
        {
            List<Component> lines = getRestrictionLines(display.entry);
            if (lines.isEmpty()) return;

            tooltip.add(Component.translatable("echoes.jei.restrictions"));
            for (Component line : lines)
                tooltip.add(Component.literal("- ").append(line).withStyle(ChatFormatting.GRAY));
        }
    }

    private static List<Component> getRestrictionLines(TimelessLootEntry entry)
    {
        List<Component> lines = new ArrayList<>();

        for (Restriction restriction : entry.restrictions())
        {
            if (!restriction.isEnabled())
                continue;

            Component text = restriction.getJeiText();

            //empty text hides the restriction from jei
            if (text.getString().isEmpty())
                continue;

            lines.add(text);
        }

        return lines;
    }

    private static void drawTrimmed(GuiGraphics guiGraphics, Font font, Component text, int x, int y, int maxWidth)
    {
        if (font.width(text) <= maxWidth)
        {
            guiGraphics.drawString(font, text, x, y, TEXT_COLOR, false);
            return;
        }

        FormattedText trimmed = font.substrByWidth(text, maxWidth - font.width("..."));
        FormattedText withDots = FormattedText.composite(trimmed, FormattedText.of("..."));
        guiGraphics.drawString(font, Language.getInstance().getVisualOrder(withDots), x, y, TEXT_COLOR, false);
    }
}
