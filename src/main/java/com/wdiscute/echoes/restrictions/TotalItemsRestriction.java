package com.wdiscute.echoes.restrictions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.builder.BuilderField;
import com.wdiscute.echoes.registry.ECRestrictions;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class TotalItemsRestriction extends Restriction
{
    public static final MapCodec<TotalItemsRestriction> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.INT.optionalFieldOf("count", 1).forGetter(o -> o.count)
            ).apply(instance, TotalItemsRestriction::new));

    private final int count;

    public TotalItemsRestriction()
    {
        this(1);
    }

    public TotalItemsRestriction(int count)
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
            total += player.getInventory().getItem(i).getCount();

        if (total < count) return IMPOSSIBLE;

        return 0;
    }

    @Override
    public Component getDefaultJeiText()
    {
        return Component.translatable("echoes.restriction.total_items", count);
    }

    @Override
    public List<BuilderField<Restriction>> getBuilderFields()
    {
        return List.of(BuilderField.number("echoes.level_builder.count_label", count, 1, 9999, TotalItemsRestriction::new));
    }

    @Override
    public MapCodec<? extends Restriction> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<Restriction, Restriction> getRegistryHolder()
    {
        return ECRestrictions.TOTAL_ITEMS;
    }
}
