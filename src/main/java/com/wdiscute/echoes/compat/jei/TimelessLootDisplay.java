package com.wdiscute.echoes.compat.jei;

import com.wdiscute.echoes.timeless.TimelessLootEntry;

//plain class on purpose, jei hides recipes by equality and equal loot entries would hide each other after a resync
public final class TimelessLootDisplay
{
    public final TimelessLootEntry entry;
    public final boolean isChest;

    public TimelessLootDisplay(TimelessLootEntry entry, boolean isChest)
    {
        this.entry = entry;
        this.isChest = isChest;
    }
}
