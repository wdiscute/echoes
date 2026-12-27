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

public class DepthRestriction extends Restriction
{
    public static final MapCodec<DepthRestriction> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.INT.optionalFieldOf("min", Integer.MIN_VALUE).forGetter(o -> o.min),
                    Codec.INT.optionalFieldOf("max", Integer.MAX_VALUE).forGetter(o -> o.max)
            ).apply(instance, DepthRestriction::new));

    private final int min;
    private final int max;

    public DepthRestriction()
    {
        this(Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    public DepthRestriction(int min, int max)
    {
        this.min = min;
        this.max = max;
    }

    public DepthRestriction(int min)
    {
        this.min = min;
        this.max = Integer.MAX_VALUE;
    }

    @Override
    public int adjustWeight(int currentChance, @Nullable TimelessInstance instance, @Nullable Player player, @Nullable Entity killedEntity)
    {
        if (instance == null) return IMPOSSIBLE;

        //outside the allowed depth range
        if (instance.type.getDepth() < min || instance.type.getDepth() > max) return IMPOSSIBLE;

        return 0;
    }

    @Override
    public Component getDefaultJeiText()
    {
        boolean hasMin = min != Integer.MIN_VALUE;
        boolean hasMax = max != Integer.MAX_VALUE;

        if (hasMin && hasMax)
            return Component.translatable("echoes.restriction.depth.range", min, max);

        if (hasMin)
            return Component.translatable("echoes.restriction.depth.min", min);

        if (hasMax)
            return Component.translatable("echoes.restriction.depth.max", max);

        return Component.empty();
    }

    @Override
    public List<BuilderField<Restriction>> getBuilderFields()
    {
        return List.of(
                BuilderField.optionalNumber("echoes.level_builder.min_depth_label", min, Integer.MIN_VALUE, -1, 10000, o -> new DepthRestriction(o, max)),
                BuilderField.optionalNumber("echoes.level_builder.max_depth_label", max, Integer.MAX_VALUE, -1, 10000, o -> new DepthRestriction(min, o)));
    }

    @Override
    public MapCodec<? extends Restriction> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<Restriction, Restriction> getRegistryHolder()
    {
        return ECRestrictions.DEPTH;
    }
}
