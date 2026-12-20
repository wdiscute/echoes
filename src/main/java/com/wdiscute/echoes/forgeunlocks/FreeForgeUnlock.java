package com.wdiscute.echoes.forgeunlocks;

import com.mojang.serialization.MapCodec;
import com.wdiscute.echoes.registry.ECForgeUnlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.DeferredHolder;

public class FreeForgeUnlock extends ForgeUnlock
{
    public static final MapCodec<FreeForgeUnlock> CODEC = MapCodec.unit(FreeForgeUnlock::new);

    @Override
    public boolean isMet(ServerPlayer sp)
    {
        return true;
    }

    @Override
    public Component getDefaultDescription()
    {
        return Component.empty();
    }

    @Override
    public MapCodec<? extends ForgeUnlock> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<ForgeUnlock, ForgeUnlock> getRegistryHolder()
    {
        return ECForgeUnlocks.FREE;
    }
}
