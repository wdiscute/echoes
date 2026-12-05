package com.wdiscute.echoes.compat;

import com.wdiscute.echoes.timeless.TimelessLootEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

public final class LootLayout
{
    public static final int WIDTH = 160;
    public static final int LINE_HEIGHT = 10;
    public static final int RESTRICTIONS_Y = 24;
    public static final int INDENT = 4;

    public static final int TEXT_COLOR = 0xFF404040;
    public static final int SUBTLE_COLOR = 0xFF808080;

    //restrictions wrapped to the recipe width, each entry in the list is one drawn line
    public static List<FormattedCharSequence> wrapRestrictions(TimelessLootEntry entry)
    {
        List<FormattedCharSequence> lines = new ArrayList<>();
        Font font = Minecraft.getInstance().font;

        for (Component text : entry.getRestrictionTexts())
            lines.addAll(font.split(Component.literal("- ").append(text), WIDTH - INDENT));

        return lines;
    }

    //header line ("Restrictions:" or "No restrictions") plus one per wrapped line
    public static int getHeight(int restrictionLines)
    {
        return RESTRICTIONS_Y + LINE_HEIGHT * (1 + restrictionLines);
    }
}
