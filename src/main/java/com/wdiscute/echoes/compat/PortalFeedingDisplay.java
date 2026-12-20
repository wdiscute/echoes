package com.wdiscute.echoes.compat;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.registry.ECDataMaps;
import com.wdiscute.utils.Utils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class PortalFeedingDisplay
{
    public static final int WIDTH = 160;
    public static final int HEIGHT = 20;

    public final ResourceLocation id;
    public final ItemStack stack;
    public final List<Component> lines = new ArrayList<>();

    public PortalFeedingDisplay(ResourceKey<Item> key, Utils.Duo<Float, Integer> feeding)
    {
        this.id = key.location();
        this.stack = new ItemStack(BuiltInRegistries.ITEM.get(key));

        //percent of the time left
        if (feeding.first() != 0)
            lines.add(Component.translatable("echoes.jei.feeding_percent", Echoes.FORMAT.format(feeding.first())));

        //flat seconds
        if (feeding.second() != 0)
            lines.add(Component.translatable("echoes.jei.feeding_seconds", feeding.second()));
    }

    public static List<PortalFeedingDisplay> getAll()
    {
        List<PortalFeedingDisplay> displays = new ArrayList<>();

        for (Map.Entry<ResourceKey<Item>, Utils.Duo<Float, Integer>> entry : BuiltInRegistries.ITEM.getDataMap(ECDataMaps.PORTAL_FEEDING).entrySet())
        {
            PortalFeedingDisplay display = new PortalFeedingDisplay(entry.getKey(), entry.getValue());

            //skip items that take no time off
            if (display.lines.isEmpty())
                continue;

            displays.add(display);
        }

        return displays;
    }
}
