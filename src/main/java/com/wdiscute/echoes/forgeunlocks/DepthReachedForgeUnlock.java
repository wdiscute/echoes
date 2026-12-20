package com.wdiscute.echoes.forgeunlocks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECForgeUnlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.DeferredHolder;

public class DepthReachedForgeUnlock extends ForgeUnlock
{
    public static final MapCodec<DepthReachedForgeUnlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.INT.fieldOf("depth").forGetter(o -> o.depth)
            ).apply(instance, DepthReachedForgeUnlock::new));

    private final int depth;

    public DepthReachedForgeUnlock()
    {
        this(1);
    }

    public DepthReachedForgeUnlock(int depth)
    {
        this.depth = depth;
    }

    //deepest stage the player ever reached
    @Override
    public boolean isMet(ServerPlayer sp)
    {
        return sp.getData(ECDataAttachments.TIMELESS_DATA).maxStage() >= depth;
    }

    @Override
    public Component getDefaultDescription()
    {
        return Component.translatable("echoes.forge_unlock.depth_reached", depth);
    }

    @Override
    public MapCodec<? extends ForgeUnlock> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<ForgeUnlock, ForgeUnlock> getRegistryHolder()
    {
        return ECForgeUnlocks.DEPTH_REACHED;
    }
}
