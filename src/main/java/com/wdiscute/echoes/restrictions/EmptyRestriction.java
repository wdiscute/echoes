package com.wdiscute.echoes.restrictions;

import com.mojang.serialization.MapCodec;
import com.wdiscute.echoes.registry.ECRestrictions;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

public class EmptyRestriction extends Restriction
{
    public static final EmptyRestriction INSTANCE = new EmptyRestriction();
    public static final MapCodec<EmptyRestriction> CODEC = MapCodec.unit(INSTANCE);

    @Override
    public int adjustWeight(int currentChance, @Nullable TimelessInstance instance, @Nullable Entity entity)
    {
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
        return ECRestrictions.EMPTY;
    }
}
