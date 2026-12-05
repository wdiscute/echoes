package com.wdiscute.echoes.compat;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.Rarity;
import com.wdiscute.echoes.upgrades.BlacksmithTrade;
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
    public final ResourceLocation tradeId;
    public final Rarity rarity;
    //null for trades, the previous rarity's item for upgrades
    @Nullable
    public final ItemStack upgradeFrom;
    public final List<ItemStack> cost;
    public final ItemStack output;

    public BlacksmithDisplay(ResourceLocation tradeId, Rarity rarity, @Nullable ItemStack upgradeFrom, List<ItemStack> cost, ItemStack output)
    {
        this.tradeId = tradeId;
        this.rarity = rarity;
        this.upgradeFrom = upgradeFrom;
        this.cost = cost;
        this.output = output;
    }

    public static List<BlacksmithDisplay> getTrades()
    {
        List<BlacksmithDisplay> displays = new ArrayList<>();
        Registry<BlacksmithTrade> registry = getRegistry();
        if (registry == null) return displays;

        for (BlacksmithTrade trade : registry)
        {
            BlacksmithTrade.Entry base = trade.getBase();
            if (base.item().isEmpty())
                continue;

            displays.add(new BlacksmithDisplay(registry.getKey(trade), base.rarity(), null, toStacks(base.cost()), base.item().toStack()));
        }

        return displays;
    }

    public static List<BlacksmithDisplay> getUpgrades()
    {
        List<BlacksmithDisplay> displays = new ArrayList<>();
        Registry<BlacksmithTrade> registry = getRegistry();
        if (registry == null) return displays;

        for (BlacksmithTrade trade : registry)
        {
            if (!trade.hasUpgrades())
                continue;

            //same lookup as the upgrader, each entry upgrades into the entry of the next rarity
            for (BlacksmithTrade.Entry from : trade.entries())
            {
                BlacksmithTrade.Entry next = trade.getNext(from.rarity());
                if (next == null || from.item().isEmpty() || next.item().isEmpty())
                    continue;

                displays.add(new BlacksmithDisplay(registry.getKey(trade), next.rarity(), from.item().toStack(), toStacks(next.cost()), next.item().toStack()));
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

    //trades are a synced datapack registry, available on the client once connected
    @Nullable
    private static Registry<BlacksmithTrade> getRegistry()
    {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) return null;

        return connection.registryAccess().registry(Echoes.BLACKSMITH_TRADE_KEY).orElse(null);
    }
}
