package com.wdiscute.echoes.forgeunlocks;

import com.mojang.serialization.MapCodec;
import com.wdiscute.echoes.registry.ECForgeUnlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.DeferredHolder;

public class BlueprintForgeUnlock extends ForgeUnlock
{
    public static final MapCodec<BlueprintForgeUnlock> CODEC = MapCodec.unit(BlueprintForgeUnlock::new);

    //only learned from the blueprint item
    @Override
    public boolean isMet(ServerPlayer sp)
    {
        return false;
    }

    @Override
    public Component getDefaultDescription()
    {
        return Component.translatable("echoes.forge_unlock.blueprint");
    }

    @Override
    public MapCodec<? extends ForgeUnlock> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<ForgeUnlock, ForgeUnlock> getRegistryHolder()
    {
        return ECForgeUnlocks.BLUEPRINT;
    }
}
