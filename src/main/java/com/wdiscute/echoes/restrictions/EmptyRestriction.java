package com.wdiscute.echoes.restrictions;

import com.mojang.serialization.MapCodec;
import com.wdiscute.echoes.registry.ECRestrictions;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

public class EmptyRestriction extends Restriction
{
    public static final MapCodec<EmptyRestriction> CODEC = MapCodec.unit(EmptyRestriction::new);

    @Override
    public int adjustWeight(int currentChance, @Nullable TimelessInstance instance, @Nullable Player player, @Nullable Entity killedEntity)
    {
        return 0;
    }

    @Override
    public boolean isBuildable()
    {
        return false;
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
