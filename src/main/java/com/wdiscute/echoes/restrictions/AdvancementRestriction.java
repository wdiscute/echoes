package com.wdiscute.echoes.restrictions;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.registry.ECRestrictions;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

public class AdvancementRestriction extends Restriction
{
    public static final MapCodec<AdvancementRestriction> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    ResourceLocation.CODEC.fieldOf("advancement").forGetter(o -> o.advancement)
            ).apply(instance, AdvancementRestriction::new));

    private final ResourceLocation advancement;

    public AdvancementRestriction()
    {
        this(ResourceLocation.withDefaultNamespace("story/root"));
    }

    public AdvancementRestriction(ResourceLocation advancement)
    {
        this.advancement = advancement;
    }

    @Override
    public int adjustWeight(int currentChance, @Nullable TimelessInstance instance, @Nullable Entity entity)
    {
        //advancements only exist on server players
        if (!(entity instanceof ServerPlayer sp)) return IMPOSSIBLE;

        AdvancementHolder holder = sp.server.getAdvancements().get(advancement);
        if (holder == null) return IMPOSSIBLE;

        if (!sp.getAdvancements().getOrStartProgress(holder).isDone()) return IMPOSSIBLE;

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
        return ECRestrictions.ADVANCEMENT;
    }
}
