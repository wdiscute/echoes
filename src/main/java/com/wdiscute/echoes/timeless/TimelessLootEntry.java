package com.wdiscute.echoes.timeless;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECDataEntries;
import com.wdiscute.echoes.restrictions.Restriction;
import com.wdiscute.utils.MaybeStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public record TimelessLootEntry(MaybeStack stack, int weight, float timelessChance, List<Restriction> restrictions)
{
    public TimelessLootEntry(MaybeStack stack, int weight, float timelessChance, Restriction... restrictions)
    {
        this(stack, weight, timelessChance, Arrays.stream(restrictions).toList());
    }

    public TimelessLootEntry(MaybeStack stack, int weight, Restriction... restrictions)
    {
        this(stack, weight, 0, Arrays.stream(restrictions).toList());
    }

    public static final Codec<TimelessLootEntry> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    MaybeStack.CODEC.fieldOf("stack").forGetter(TimelessLootEntry::stack),
                    Codec.INT.fieldOf("weight").forGetter(TimelessLootEntry::weight),
                    Codec.FLOAT.optionalFieldOf("timeless_chance", 0f).forGetter(TimelessLootEntry::timelessChance),
                    Restriction.CODEC.listOf().optionalFieldOf("restrictions", List.of()).forGetter(TimelessLootEntry::restrictions)
            ).apply(instance, TimelessLootEntry::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, TimelessLootEntry> STREAM_CODEC =
            StreamCodec.composite(
                    MaybeStack.STREAM_CODEC, TimelessLootEntry::stack,
                    ByteBufCodecs.VAR_INT, TimelessLootEntry::weight,
                    ByteBufCodecs.FLOAT, TimelessLootEntry::timelessChance,
                    ByteBufCodecs.fromCodecWithRegistries(Restriction.CODEC.listOf()), TimelessLootEntry::restrictions,
                    TimelessLootEntry::new
            );

    public int getWeight(@Nullable TimelessInstance instance, @Nullable Player player, @Nullable Entity killedEntity)
    {
        return Restriction.resolveWeight(weight, restrictions, instance, player, killedEntity);
    }

    //one stack per item, each one rolls timelessChance to become timeless
    public List<ItemStack> rollStacks(RandomSource randomSource)
    {
        List<ItemStack> stacks = new ArrayList<>();
        ItemStack itemStack = stack.toStack();

        for (int i = 0; i < itemStack.getCount(); i++)
        {
            ItemStack single = itemStack.copyWithCount(1);

            if (randomSource.nextFloat() < timelessChance)
                single.set(ECDataComponents.TIMELESS, UUID.randomUUID());

            stacks.add(single);
        }

        return stacks;
    }

    //restriction texts shown in jei/emi, disabled and empty ones are skipped
    public List<Component> getRestrictionTexts()
    {
        List<Component> lines = new ArrayList<>();

        for (Restriction restriction : restrictions)
        {
            if (!restriction.isEnabled())
                continue;

            Component text = restriction.getJeiText();

            if (text.getString().isEmpty())
                continue;

            lines.add(text);
        }

        return lines;
    }

    public static List<ItemStack> resolveStacks(RandomSource randomSource, @Nullable TimelessInstance instance, @Nullable Player player, @Nullable Entity killedEntity, float rolls, boolean isChest)
    {
        List<ItemStack> loot = new ArrayList<>();

        //add +1 based on extra float as a chance
        if (randomSource.nextFloat() < rolls % 1)
            rolls++;

        for (int i = 0; i < (int) rolls; i++)
        {
            TimelessLootEntry randomLoot = TimelessLootEntry.getRandomLoot(randomSource, instance, player, killedEntity, isChest);
            if (randomLoot != null)
                loot.addAll(randomLoot.rollStacks(randomSource));
        }

        return loot;
    }

    public static @Nullable TimelessLootEntry getRandomLoot(RandomSource randomSource, @Nullable TimelessInstance instance, @Nullable Player player, @Nullable Entity killedEntity, boolean isChest)
    {
        List<TimelessLootEntry> entries = isChest ? ECDataEntries.CHEST_LOOT.get() : ECDataEntries.TIMELESS_LOOT.get();

        if (entries.isEmpty())
            return null;

        int[] weights = new int[entries.size()];
        int totalWeight = 0;

        for (int i = 0; i < entries.size(); i++)
        {
            weights[i] = entries.get(i).getWeight(instance, player, killedEntity);
            totalWeight += weights[i];
        }

        if (totalWeight <= 0)
            return null;

        int random = randomSource.nextInt(totalWeight);

        for (int i = 0; i < entries.size(); i++)
        {
            random -= weights[i];

            if (random < 0)
                return entries.get(i);
        }

        return null;
    }
}
