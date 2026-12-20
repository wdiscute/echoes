package com.wdiscute.echoes.forgeunlocks;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.registry.ECForgeUnlocks;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.DeferredHolder;

public class AdvancementForgeUnlock extends ForgeUnlock
{
    public static final MapCodec<AdvancementForgeUnlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    ResourceLocation.CODEC.fieldOf("advancement").forGetter(o -> o.advancement)
            ).apply(instance, AdvancementForgeUnlock::new));

    private final ResourceLocation advancement;

    public AdvancementForgeUnlock()
    {
        this(ResourceLocation.withDefaultNamespace("story/root"));
    }

    public AdvancementForgeUnlock(ResourceLocation advancement)
    {
        this.advancement = advancement;
    }

    @Override
    public boolean isMet(ServerPlayer sp)
    {
        AdvancementHolder holder = sp.server.getAdvancements().get(advancement);
        if (holder == null) return false;

        return sp.getAdvancements().getOrStartProgress(holder).isDone();
    }

    @Override
    public Component getDefaultDescription()
    {
        return Component.translatable("echoes.forge_unlock.advancement", advancement.toString());
    }

    @Override
    public MapCodec<? extends ForgeUnlock> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<ForgeUnlock, ForgeUnlock> getRegistryHolder()
    {
        return ECForgeUnlocks.ADVANCEMENT;
    }
}
