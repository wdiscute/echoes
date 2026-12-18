package com.wdiscute.echoes.compat;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.Rarity;
import com.wdiscute.echoes.upgrades.BlacksmithEntry;
import com.wdiscute.utils.MaybeStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class BlacksmithDisplay
{
    public final ResourceLocation entryId;
    public final Rarity rarity;
    //null for forging, the previous rarity's item for tempering
    @Nullable
    public final ItemStack upgradeFrom;
    public final List<ItemStack> cost;
    public final ItemStack output;

    public BlacksmithDisplay(ResourceLocation entryId, Rarity rarity, @Nullable ItemStack upgradeFrom, List<ItemStack> cost, ItemStack output)
    {
        this.entryId = entryId;
        this.rarity = rarity;
        this.upgradeFrom = upgradeFrom;
        this.cost = cost;
        this.output = output;
    }

    public static List<BlacksmithDisplay> getForging()
    {
        List<BlacksmithDisplay> displays = new ArrayList<>();
        Registry<BlacksmithEntry> registry = getRegistry();
        if (registry == null) return displays;

        for (BlacksmithEntry entry : registry)
        {
            BlacksmithEntry.Tier base = entry.getBase();
            if (base.item().isEmpty())
                continue;

            ResourceLocation id = registry.getKey(entry);
            displays.add(new BlacksmithDisplay(id, base.rarity(), null, toStacks(entry.forgeCost()), BlacksmithEntry.makeStack(base, id)));
        }

        return displays;
    }

    //one strike's cost for every rarity step
    public static List<BlacksmithDisplay> getTempering()
    {
        List<BlacksmithDisplay> displays = new ArrayList<>();
        Registry<BlacksmithEntry> registry = getRegistry();
        if (registry == null) return displays;

        for (BlacksmithEntry entry : registry)
        {
            for (BlacksmithEntry.Tier from : entry.tiers())
            {
                BlacksmithEntry.Tier next = entry.getNext(from.rarity());
                if (next == null || from.item().isEmpty() || next.item().isEmpty())
                    continue;

                ResourceLocation id = registry.getKey(entry);
                displays.add(new BlacksmithDisplay(id, next.rarity(), BlacksmithEntry.makeStack(from, id), toStacks(next.tapCost()), BlacksmithEntry.makeStack(next, id)));
            }
        }

        return displays;
    }

    public static int getMaxCostSize(List<BlacksmithDisplay> displays)
    {
        int max = 0;
        for (BlacksmithDisplay display : displays)
            max = Math.max(max, display.cost.size());
        return max;
    }

    private static List<ItemStack> toStacks(List<MaybeStack> maybeStacks)
    {
        List<ItemStack> stacks = new ArrayList<>();
        for (MaybeStack maybeStack : maybeStacks)
        {
            if (!maybeStack.isEmpty())
                stacks.add(maybeStack.toStack());
        }
        return stacks;
    }

    //entries are a synced datapack registry, available on the client once connected
    @Nullable
    private static Registry<BlacksmithEntry> getRegistry()
    {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) return null;

        return connection.registryAccess().registry(Echoes.BLACKSMITH_ENTRY_KEY).orElse(null);
    }
}
