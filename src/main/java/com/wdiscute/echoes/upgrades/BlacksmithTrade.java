package com.wdiscute.echoes.upgrades;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.Rarity;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.restrictions.Restriction;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record BlacksmithTrade(List<Entry> entries, int weight, boolean hasUpgrades, List<Restriction> restrictions)
{
    public BlacksmithTrade(List<Entry> entries, int weight, boolean hasUpgrades)
    {
        this(entries, weight, hasUpgrades, List.of());
    }

    public Entry getBase()
    {
        return entries.stream().filter(o -> o.rarity.equals(Rarity.COMMON)).findAny().orElse(Entry.EMPTY);
    }

    public List<MaybeStack> getDisplayCost()
    {
        return getBase().cost;
    }

    public static @Nullable Utils.Duo<Entry, ResourceLocation> getRandomTradeForDisplay(ServerLevel sl, @Nullable TimelessInstance instance, @Nullable Player player, Set<ResourceLocation> excluded)
    {
        Utils.Duo<BlacksmithTrade, ResourceLocation> randomTrade = getRandomTrade(sl, instance, player, excluded);
        if (randomTrade == null)
            return null;

        return new Utils.Duo<>(randomTrade.first().getBase(), randomTrade.second());
    }

    //null if no trade can be picked
    public static @Nullable Utils.Duo<BlacksmithTrade, ResourceLocation> getRandomTrade(ServerLevel sl, @Nullable TimelessInstance instance, @Nullable Player player, Set<ResourceLocation> excluded)
    {
        Registry<BlacksmithTrade> registry = sl.registryAccess().registryOrThrow(Echoes.BLACKSMITH_TRADE_KEY);
        List<BlacksmithTrade> trades = registry.stream().toList();
        Set<ResourceLocation> owned = player == null ? Set.of() : getOwnedTrades(player);

        int[] weights = new int[trades.size()];
        int totalWeight = 0;

        for (int i = 0; i < trades.size(); i++)
        {
            weights[i] = getWeight(trades.get(i), registry.getKey(trades.get(i)), instance, player, owned, excluded);
            totalWeight += weights[i];
        }

        //every trade was excluded, allow repeats
        if (totalWeight <= 0 && !excluded.isEmpty())
            return getRandomTrade(sl, instance, player, Set.of());

        if (totalWeight <= 0)
            return null;

        int random = sl.getRandom().nextInt(totalWeight);

        for (int i = 0; i < trades.size(); i++)
        {
            random -= weights[i];

            if (random < 0)
                return new Utils.Duo<>(trades.get(i), registry.getKey(trades.get(i)));
        }

        throw new IllegalStateException("New Advancement Obtained: How did we get here?");
    }

    private static int getWeight(BlacksmithTrade trade, ResourceLocation id, @Nullable TimelessInstance instance, @Nullable Player player,
                                 Set<ResourceLocation> owned, Set<ResourceLocation> excluded)
    {
        if (excluded.contains(id))
            return 0;

        int weight = Restriction.resolveWeight(trade.weight(), trade.restrictions(), instance, player, null);

        //trades the player already owns are 4 times less likely
        return owned.contains(id) ? weight : weight * 4;
    }

    //trade ids of items in the player's inventory, prisma storage and stored timeless inventory
    private static Set<ResourceLocation> getOwnedTrades(Player player)
    {
        List<ItemStack> stacks = new ArrayList<>();

        for (int i = 0; i < player.getInventory().getContainerSize(); i++)
            stacks.add(player.getInventory().getItem(i));

        for (MaybeStack stored : player.getData(ECDataAttachments.PRISMA_STORAGE))
            stacks.add(stored.toStack());

        for (MaybeStack stored : player.getData(ECDataAttachments.TIMELESS_INVENTORY).inventory().values())
            stacks.add(stored.toStack());

        Set<ResourceLocation> owned = new HashSet<>();
        for (ItemStack stack : stacks)
        {
            Utils.Duo<Rarity, ResourceLocation> tradeInfo = stack.get(ECDataComponents.TRADE_INFO);
            if (tradeInfo != null)
                owned.add(tradeInfo.second());
        }

        return owned;
    }

    public static final BlacksmithTrade EMPTY = new BlacksmithTrade(List.of(), 0, false);

    public static final Codec<BlacksmithTrade> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Entry.CODEC.listOf().fieldOf("entries").forGetter(BlacksmithTrade::entries),
            Codec.INT.fieldOf("weight").forGetter(BlacksmithTrade::weight),
            Codec.BOOL.fieldOf("has_upgrades").forGetter(BlacksmithTrade::hasUpgrades),
            Restriction.CODEC.listOf().optionalFieldOf("restrictions", List.of()).forGetter(BlacksmithTrade::restrictions)
    ).apply(instance, BlacksmithTrade::new));

    public Entry getNext(Rarity rarity)
    {
        return entries.stream().filter(o -> o.rarity == rarity.next()).findAny().orElse(null);
    }

    public record Entry(Rarity rarity, MaybeStack item, List<MaybeStack> cost)
    {
        public static final Entry EMPTY = new Entry(Rarity.COMMON, MaybeStack.EMPTY, List.of());

        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Rarity.CODEC.fieldOf("rarity").forGetter(Entry::rarity),
                MaybeStack.CODEC.fieldOf("item").forGetter(Entry::item),
                MaybeStack.CODEC.listOf().fieldOf("cost").forGetter(Entry::cost)
        ).apply(instance, Entry::new));
    }
}
