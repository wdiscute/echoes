package com.wdiscute.echoes.restrictions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.builder.BuilderField;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECRestrictions;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class TimelessItemsRestriction extends Restriction
{
    public static final MapCodec<TimelessItemsRestriction> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.INT.optionalFieldOf("count", 1).forGetter(o -> o.count)
            ).apply(instance, TimelessItemsRestriction::new));

    private final int count;

    public TimelessItemsRestriction()
    {
        this(1);
    }

    public TimelessItemsRestriction(int count)
    {
        this.count = count;
    }

    @Override
    public int adjustWeight(int currentChance, @Nullable TimelessInstance instance, @Nullable Player player, @Nullable Entity killedEntity)
    {
        if (player == null) return IMPOSSIBLE;

        //every item in every stack
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++)
        {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.has(ECDataComponents.TIMELESS))
                total += stack.getCount();
        }

        if (total < count) return IMPOSSIBLE;

        return 0;
    }

    @Override
    public Component getDefaultJeiText()
    {
        return Component.translatable("echoes.restriction.timeless_items", count);
    }

    @Override
    public List<BuilderField<Restriction>> getBuilderFields()
    {
        return List.of(BuilderField.number("echoes.level_builder.count_label", count, 1, 9999, TimelessItemsRestriction::new));
    }

    @Override
    public MapCodec<? extends Restriction> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<Restriction, Restriction> getRegistryHolder()
    {
        return ECRestrictions.TIMELESS_ITEMS;
    }
}
