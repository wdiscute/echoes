package com.wdiscute.echoes.restrictions;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.builder.BuilderField;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public abstract class Restriction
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
                            return withJeiTextField(EmptyRestriction.CODEC);
                        }
                        return withJeiTextField(r.getCodecOrThrow());
                    });

    //text shown in jei, null falls back to getDefaultJeiText()
    @Nullable
    protected Component jeiText;

    //adds the optional "jei_text" field on top of every restriction's own codec
    @SuppressWarnings("unchecked")
    private static MapCodec<Restriction> withJeiTextField(MapCodec<? extends Restriction> codec)
    {
        MapCodec<Restriction> base = (MapCodec<Restriction>) codec;

        return Codec.mapPair(base, ComponentSerialization.CODEC.optionalFieldOf("jei_text")).xmap(
                o ->
                {
                    o.getSecond().ifPresent(text -> o.getFirst().jeiText = text);
                    return o.getFirst();
                },
                o -> Pair.of(o, Optional.ofNullable(o.jeiText)));
    }

    public Restriction withJeiText(Component jeiText)
    {
        this.jeiText = jeiText;
        return this;
    }

    public Component getJeiText()
    {
        if (jeiText != null) return jeiText;
        return getDefaultJeiText();
    }

    //description used in jei when no jei_text was given, empty to hide
    public Component getDefaultJeiText()
    {
        return Component.empty();
    }

    public ResourceLocation getId()
    {
        return getRegistryHolderOrThrow().getId();
    }

    public Component getName()
    {
        return Component.translatable(getId().toLanguageKey("restriction"));
    }

    public Component getInfo()
    {
        return Component.translatable(getId().toLanguageKey("restriction", "info"));
    }

    //if it can be added to levels in the level builder
    public boolean isBuildable()
    {
        return true;
    }

    //fields the level builder shows for this restriction
    public List<BuilderField<Restriction>> getBuilderFields()
    {
        return List.of();
    }

    //version used by an exported level, for restrictions that need its id
    public Restriction forLevel(ResourceLocation level)
    {
        return this;
    }

    public static List<Restriction> getBuildableRestrictions()
    {
        return Echoes.RESTRICTION_REGISTRY.stream().filter(Restriction::isBuildable).toList();
    }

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

    public static int resolveWeight(int baseWeight, List<Restriction> restrictions, @Nullable TimelessInstance instance, @Nullable Player player, @Nullable Entity killedEntity)
    {
        int weight = baseWeight;

        for (Restriction restriction : restrictions)
        {
            if (!restriction.isEnabled())
                continue;

            int toAdd = restriction.adjustWeight(weight, instance, player, killedEntity);

            //impossible, skip the remaining restrictions
            if (toAdd == IMPOSSIBLE)
                return 0;

            weight += toAdd;
        }

        return Math.max(0, weight);
    }

    //returns the value to add to the current weight, or IMPOSSIBLE
    //player is who opened the chest or killed the mob, killedEntity is only set for mob drops
    public abstract int adjustWeight(int currentChance, @Nullable TimelessInstance instance, @Nullable Player player, @Nullable Entity killedEntity);

    public boolean isEnabled()
    {
        return true;
    }
}
