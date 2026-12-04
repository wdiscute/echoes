package com.wdiscute.echoes.restrictions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public abstract class Restriction implements Comparable<Restriction>
{
    //returned by adjustWeight when the entry can never be picked
    public static final int IMPOSSIBLE = -9999;

    public static final Codec<Restriction> CODEC = ResourceLocation.CODEC
            .dispatch(restriction -> restriction.getRegistryHolderOrThrow().getId(),
                    loc ->
                    {
                        Restriction r = Echoes.RESTRICTION_REGISTRY.get(loc);
                        if (r == null)
                        {
                            Echoes.LOGGER.error("Restriction {} is not registered! " +
                                                "Make sure it's not dependent on another mod, and that you spelt the name correctly. " +
                                                "Using empty restriction instead.", loc);
                            return EmptyRestriction.CODEC;
                        }
                        return r.getCodecOrThrow();
                    });

    public abstract MapCodec<? extends Restriction> codec();

    public abstract DeferredHolder<Restriction, Restriction> getRegistryHolder();

    public DeferredHolder<Restriction, Restriction> getRegistryHolderOrThrow()
    {
        if (getRegistryHolder() == null)
            throw new IllegalStateException("Restriction " + this + " does not have a registry holder!");
        return getRegistryHolder();
    }

    public MapCodec<? extends Restriction> getCodecOrThrow()
    {
        if (codec() == null) throw new IllegalStateException("Restriction " + this + " does not have a codec!");
        return codec();
    }

    public static int resolveWeight(int baseWeight, List<Restriction> restrictions, @Nullable TimelessInstance instance, @Nullable Entity entity)
    {
        int weight = baseWeight;

        for (Restriction restriction : restrictions)
        {
            if (!restriction.isEnabled())
                continue;

            int toAdd = restriction.adjustWeight(weight, instance, entity);

            //impossible, skip the remaining restrictions
            if (toAdd == IMPOSSIBLE)
                return 0;

            weight += toAdd;
        }

        return Math.max(0, weight);
    }

    //returns the value to add to the current weight, or IMPOSSIBLE
    public abstract int adjustWeight(int currentChance, @Nullable TimelessInstance instance, @Nullable Entity entity);

    public boolean isEnabled()
    {
        return true;
    }

    public int getSortPriority()
    {
        return 0;
    }

    @Override
    public int compareTo(Restriction other)
    {
        return Integer.compare(this.getSortPriority(), other.getSortPriority());
    }
}
