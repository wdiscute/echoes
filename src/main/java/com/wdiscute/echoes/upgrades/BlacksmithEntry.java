package com.wdiscute.echoes.upgrades;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Rarity;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECDataEntries;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;

public record BlacksmithEntry(List<MaybeStack> forgeCost, List<Tier> tiers)
{
    public Tier getBase()
    {
        return tiers.stream().filter(o -> o.rarity == Rarity.COMMON).findAny().orElse(Tier.EMPTY);
    }

    public @Nullable Tier getTier(Rarity rarity)
    {
        return tiers.stream().filter(o -> o.rarity == rarity).findAny().orElse(null);
    }

    //null when the rarity is the last one this entry has
    public @Nullable Tier getNext(Rarity rarity)
    {
        return getTier(rarity.next());
    }

    //item of the given tier, tagged with its entry and rarity
    public static ItemStack makeStack(Tier tier, ResourceLocation id)
    {
        ItemStack stack = tier.item().toStack();
        stack.set(ECDataComponents.BLACKSMITH_ENTRY.get(), new Utils.Duo<>(tier.rarity(), id));
        return stack;
    }

    public static boolean isUnlocked(Player player, ResourceLocation id)
    {
        return id.equals(ECDataEntries.STARTER_ITEM.get()) || player.getData(ECDataAttachments.UNLOCKED_BLUEPRINTS).contains(id);
    }

    public static final Codec<BlacksmithEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MaybeStack.CODEC.listOf().fieldOf("forge_cost").forGetter(BlacksmithEntry::forgeCost),
            Tier.CODEC.listOf().fieldOf("tiers").forGetter(BlacksmithEntry::tiers)
    ).apply(instance, BlacksmithEntry::new));

    public record Tier(Rarity rarity, MaybeStack item, List<MaybeStack> tapCost, int scoreNeeded)
    {
        public static final Tier EMPTY = new Tier(Rarity.COMMON, MaybeStack.EMPTY, List.of(), 0);

        public static final Codec<Tier> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Rarity.CODEC.fieldOf("rarity").forGetter(Tier::rarity),
                MaybeStack.CODEC.fieldOf("item").forGetter(Tier::item),
                MaybeStack.CODEC.listOf().optionalFieldOf("tap_cost", List.of()).forGetter(Tier::tapCost),
                Codec.INT.optionalFieldOf("score_needed", 0).forGetter(Tier::scoreNeeded)
        ).apply(instance, Tier::new));
    }
}
