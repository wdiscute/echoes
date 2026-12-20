package com.wdiscute.echoes.forgeunlocks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.registry.ECForgeUnlocks;
import com.wdiscute.utils.EntryOrTag;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.registries.DeferredHolder;

public class KilledEntityForgeUnlock extends ForgeUnlock
{
    public static final MapCodec<KilledEntityForgeUnlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    EntryOrTag.codec(Registries.ENTITY_TYPE).fieldOf("entity").forGetter(o -> o.entity),
                    Codec.INT.optionalFieldOf("count", 1).forGetter(o -> o.count)
            ).apply(instance, KilledEntityForgeUnlock::new));

    //entity id or #tag
    private final EntryOrTag<EntityType<?>> entity;
    private final int count;

    public KilledEntityForgeUnlock()
    {
        this(new EntryOrTag.Entry<>(ResourceKey.create(Registries.ENTITY_TYPE, ResourceLocation.withDefaultNamespace("pig"))), 1);
    }

    public KilledEntityForgeUnlock(EntryOrTag<EntityType<?>> entity, int count)
    {
        this.entity = entity;
        this.count = count;
    }

    //kills of every matching entity type, from the vanilla stats
    @Override
    public boolean isMet(ServerPlayer sp)
    {
        int kills = 0;
        for (Holder<EntityType<?>> holder : BuiltInRegistries.ENTITY_TYPE.holders().toList())
            if (entity.matches(holder, BuiltInRegistries.ENTITY_TYPE))
                kills += sp.getStats().getValue(Stats.ENTITY_KILLED.get(holder.value()));

        return kills >= count;
    }

    @Override
    public Component getDefaultDescription()
    {
        Component name;

        if (entity instanceof EntryOrTag.Tag<EntityType<?>>(var tag))
        {
            ResourceLocation loc = tag.location();
            name = Component.translatableWithFallback("tag.entity_type." + loc.getNamespace() + "." + loc.getPath().replace('/', '.'), "#" + loc);
        }
        else
        {
            name = Component.translatable(entity.getTranslation("entity"));
        }

        if (count == 1)
            return Component.translatable("echoes.forge_unlock.killed_entity", name);

        return Component.translatable("echoes.forge_unlock.killed_entity.count", name, count);
    }

    @Override
    public MapCodec<? extends ForgeUnlock> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<ForgeUnlock, ForgeUnlock> getRegistryHolder()
    {
        return ECForgeUnlocks.KILLED_ENTITY;
    }
}
