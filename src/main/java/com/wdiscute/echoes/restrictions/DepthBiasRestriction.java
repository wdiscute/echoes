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

public class DepthBiasRestriction extends Restriction
{
    public static final MapCodec<DepthBiasRestriction> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.INT.fieldOf("best_at").forGetter(o -> o.bestAt),
                    Codec.INT.fieldOf("range").forGetter(o -> o.range),
                    Codec.INT.fieldOf("weight").forGetter(o -> o.weight)
            ).apply(instance, DepthBiasRestriction::new));

    private final int bestAt;
    private final int range;
    private final int weight;

    public DepthBiasRestriction()
    {
        this(5, 5, 10);
    }

    public DepthBiasRestriction(int bestAt, int range, int weight)
    {
        this.bestAt = bestAt;
        this.range = range;
        this.weight = weight;
    }

    @Override
    public int adjustWeight(int currentChance, @Nullable TimelessInstance instance, @Nullable Player player, @Nullable Entity killedEntity)
    {
        if (instance == null) return IMPOSSIBLE;

        int distance = Math.abs(instance.type.getDepth() - bestAt);

        //outside the range
        if (distance > range) return IMPOSSIBLE;

        //full weight at best_at, falling off linearly to 0 at the edge of the range
        if (range == 0) return weight;
        float falloff = 1f - (float) distance / (range + 1);
        return Math.round(weight * falloff);
    }

    @Override
    public Component getDefaultJeiText()
    {
        return Component.translatable("echoes.restriction.depth_bias", bestAt, range, weight);
    }

    @Override
    public List<BuilderField<Restriction>> getBuilderFields()
    {
        return List.of(
                BuilderField.number("echoes.level_builder.best_depth_label", bestAt, -1, 10000, o -> new DepthBiasRestriction(o, range, weight)),
                BuilderField.number("echoes.level_builder.range_label", range, 0, 10000, o -> new DepthBiasRestriction(bestAt, o, weight)),
                BuilderField.number("echoes.level_builder.extra_weight_label", weight, 0, 10000, o -> new DepthBiasRestriction(bestAt, range, o)));
    }

    @Override
    public MapCodec<? extends Restriction> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<Restriction, Restriction> getRegistryHolder()
    {
        return ECRestrictions.DEPTH_BIAS;
    }
}
