package com.wdiscute.echoes.restrictions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.builder.BuilderField;
import com.wdiscute.echoes.registry.ECRestrictions;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.wisps.WispAPI;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class WispsRestriction extends Restriction
{
    public static final MapCodec<WispsRestriction> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.INT.optionalFieldOf("min", 0).forGetter(o -> o.min),
                    Codec.INT.optionalFieldOf("max", Integer.MAX_VALUE).forGetter(o -> o.max)
            ).apply(instance, WispsRestriction::new));

    private final int min;
    private final int max;

    public WispsRestriction()
    {
        this(1, Integer.MAX_VALUE);
    }

    public WispsRestriction(int min, int max)
    {
        this.min = min;
        this.max = max;
    }

    @Override
    public int adjustWeight(int currentChance, @Nullable TimelessInstance instance, @Nullable Player player, @Nullable Entity killedEntity)
    {
        if (player == null) return IMPOSSIBLE;

        //freed too few or too many
        int count = WispAPI.getCount(player);
        if (count < min) return IMPOSSIBLE;
        if (count > max) return IMPOSSIBLE;

        return 0;
    }

    @Override
    public Component getDefaultJeiText()
    {
        boolean hasMin = min > 0;
        boolean hasMax = max != Integer.MAX_VALUE;

        if (hasMin && hasMax)
            return Component.translatable("echoes.restriction.wisps.range", min, max);

        if (hasMin)
            return Component.translatable("echoes.restriction.wisps.min", min);

        if (hasMax)
            return Component.translatable("echoes.restriction.wisps.max", max);

        return Component.empty();
    }

    @Override
    public List<BuilderField<Restriction>> getBuilderFields()
    {
        return List.of(
                BuilderField.optionalNumber("echoes.level_builder.min_wisps_label", min, 0, 0, 10000, o -> new WispsRestriction(o, max)),
                BuilderField.optionalNumber("echoes.level_builder.max_wisps_label", max, Integer.MAX_VALUE, 0, 10000, o -> new WispsRestriction(min, o)));
    }

    @Override
    public MapCodec<? extends Restriction> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<Restriction, Restriction> getRegistryHolder()
    {
        return ECRestrictions.WISPS;
    }
}
