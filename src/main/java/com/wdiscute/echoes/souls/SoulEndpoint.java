package com.wdiscute.echoes.souls;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public record SoulEndpoint(Vec3 position, Optional<Integer> entityId)
{
    public static final Codec<SoulEndpoint> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Vec3.CODEC.fieldOf("position").forGetter(SoulEndpoint::position),
                    Codec.INT.optionalFieldOf("entity").forGetter(SoulEndpoint::entityId)
            ).apply(instance, SoulEndpoint::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, SoulEndpoint> STREAM_CODEC = StreamCodec.composite(
            StreamCodec.composite(ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new), SoulEndpoint::position,
            ByteBufCodecs.optional(ByteBufCodecs.VAR_INT), SoulEndpoint::entityId,
            SoulEndpoint::new
    );

    public static SoulEndpoint of(Vec3 position)
    {
        return new SoulEndpoint(position, Optional.empty());
    }

    public static SoulEndpoint of(Entity entity)
    {
        return new SoulEndpoint(middleOf(entity), Optional.of(entity.getId()));
    }

    public static Vec3 middleOf(Entity entity)
    {
        return entity.position().add(0, entity.getBbHeight() / 2, 0);
    }

    //middle of the entity while it's loaded, lastKnown otherwise
    public Vec3 resolve(Level level, Vec3 lastKnown)
    {
        if (entityId.isPresent() && level.getEntity(entityId.get()) instanceof Entity entity)
            return middleOf(entity);

        return lastKnown;
    }
}
