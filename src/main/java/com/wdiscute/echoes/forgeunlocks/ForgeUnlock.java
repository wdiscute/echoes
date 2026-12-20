package com.wdiscute.echoes.forgeunlocks;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.wdiscute.echoes.Echoes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public abstract class ForgeUnlock
{
    public static final Codec<ForgeUnlock> CODEC = ResourceLocation.CODEC
            .dispatch(unlock -> unlock.getRegistryHolderOrThrow().getId(),
                    loc ->
                    {
                        ForgeUnlock u = Echoes.FORGE_UNLOCK_REGISTRY.get(loc);
                        if (u == null)
                        {
                            Echoes.LOGGER.error("Forge unlock {} is not registered! " +
                                                "Make sure it's not dependent on another mod, and that you spelt the name correctly. " +
                                                "Using blueprint forge unlock instead.", loc);
                            return withDescriptionField(BlueprintForgeUnlock.CODEC);
                        }
                        return withDescriptionField(u.getCodecOrThrow());
                    });

    //text shown on the forge tab, null falls back to getDefaultDescription()
    @Nullable
    protected Component description;

    //adds the optional "description" field on top of every unlock's own codec
    @SuppressWarnings("unchecked")
    private static MapCodec<ForgeUnlock> withDescriptionField(MapCodec<? extends ForgeUnlock> codec)
    {
        MapCodec<ForgeUnlock> base = (MapCodec<ForgeUnlock>) codec;

        return Codec.mapPair(base, ComponentSerialization.CODEC.optionalFieldOf("description")).xmap(
                o ->
                {
                    o.getSecond().ifPresent(text -> o.getFirst().description = text);
                    return o.getFirst();
                },
                o -> Pair.of(o, Optional.ofNullable(o.description)));
    }

    public ForgeUnlock withDescription(Component description)
    {
        this.description = description;
        return this;
    }

    public Component getDescription()
    {
        if (description != null) return description;
        return getDefaultDescription();
    }

    //how to unlock it, shown on the forge tab while locked
    public abstract Component getDefaultDescription();

    //checked on the server every second while the entry is locked
    public abstract boolean isMet(ServerPlayer sp);

    public abstract MapCodec<? extends ForgeUnlock> codec();

    public abstract DeferredHolder<ForgeUnlock, ForgeUnlock> getRegistryHolder();

    public DeferredHolder<ForgeUnlock, ForgeUnlock> getRegistryHolderOrThrow()
    {
        if (getRegistryHolder() == null)
            throw new IllegalStateException("Forge unlock " + this + " does not have a registry holder!");
        return getRegistryHolder();
    }

    public MapCodec<? extends ForgeUnlock> getCodecOrThrow()
    {
        if (codec() == null) throw new IllegalStateException("Forge unlock " + this + " does not have a codec!");
        return codec();
    }
}
