package com.wdiscute.echoes.compat.jei;

import com.wdiscute.echoes.compat.LootLayout;
import com.wdiscute.echoes.timeless.TimelessLootEntry;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

public final class TimelessLootDisplay
{
    public final TimelessLootEntry entry;
    public final boolean isChest;
    public final List<FormattedCharSequence> restrictionLines;

    //plain class on purpose, jei hides recipes by equality and equal loot entries would hide each other after a resync
    public TimelessLootDisplay(TimelessLootEntry entry, boolean isChest)
    {
        this.entry = entry;
        this.isChest = isChest;
        this.restrictionLines = LootLayout.wrapRestrictions(entry);
    }
}
