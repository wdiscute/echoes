package com.wdiscute.echoes.restrictions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.registry.ECRestrictions;
import com.wdiscute.echoes.timeless.TimelessData;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

public class MaxUsesRestriction extends Restriction
{
    public static final MapCodec<MaxUsesRestriction> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    ResourceLocation.CODEC.fieldOf("level").forGetter(o -> o.level),
                    Codec.INT.fieldOf("max").forGetter(o -> o.max)
            ).apply(instance, MaxUsesRestriction::new));

    private final ResourceLocation level;
    private final int max;

    public MaxUsesRestriction()
    {
        this(Echoes.MISSINGNO, Integer.MAX_VALUE);
    }

    public MaxUsesRestriction(ResourceLocation level, int max)
    {
        this.level = level;
        this.max = max;
    }

    @Override
    public int adjustWeight(int currentChance, @Nullable TimelessInstance instance, @Nullable Player player, @Nullable Entity killedEntity)
    {
        if (player == null) return IMPOSSIBLE;

        //player completed the level max times already
        if (TimelessData.get(player).levelsCompleted().get(level) >= max) return IMPOSSIBLE;

        return 0;
    }

    @Override
    public MapCodec<? extends Restriction> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<Restriction, Restriction> getRegistryHolder()
    {
        return ECRestrictions.MAX_USES;
    }
}
