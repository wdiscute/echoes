package com.wdiscute.echoes.restrictions;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.registry.ECRestrictions;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.utils.EntryOrTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

public class KilledEntityRestriction extends Restriction
{
    public static final MapCodec<KilledEntityRestriction> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    EntryOrTag.codec(Registries.ENTITY_TYPE).fieldOf("entity").forGetter(o -> o.entity)
            ).apply(instance, KilledEntityRestriction::new));

    //entity id or #tag
    private final EntryOrTag<EntityType<?>> entity;

    public KilledEntityRestriction()
    {
        this(new EntryOrTag.Entry<>(ResourceKey.create(Registries.ENTITY_TYPE, ResourceLocation.withDefaultNamespace("pig"))));
    }

    public KilledEntityRestriction(EntryOrTag<EntityType<?>> entity)
    {
        this.entity = entity;
    }

    @Override
    public int adjustWeight(int currentChance, @Nullable TimelessInstance instance, @Nullable Player player, @Nullable Entity killedEntity)
    {
        //only mob drops have a killed entity
        if (killedEntity == null) return IMPOSSIBLE;

        if (!entity.matches(BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(killedEntity.getType()), BuiltInRegistries.ENTITY_TYPE))
            return IMPOSSIBLE;

        return 0;
    }

    @Override
    public Component getDefaultJeiText()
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

        return Component.translatable("echoes.restriction.killed_entity", name);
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
        return ECRestrictions.KILLED_ENTITY;
    }
}
