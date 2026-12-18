package com.wdiscute.echoes.souls;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.registry.ECParticles;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.sounds.SoundEvent;

import java.util.Optional;

public record SoulParticleOptions(SoulEndpoint from, SoulEndpoint to, int duration, Optional<Holder<SoundEvent>> arrivalSound) implements ParticleOptions
{
    public static final MapCodec<SoulParticleOptions> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    SoulEndpoint.CODEC.fieldOf("from").forGetter(SoulParticleOptions::from),
                    SoulEndpoint.CODEC.fieldOf("to").forGetter(SoulParticleOptions::to),
                    Codec.INT.fieldOf("duration").forGetter(SoulParticleOptions::duration),
                    SoundEvent.CODEC.optionalFieldOf("arrival_sound").forGetter(SoulParticleOptions::arrivalSound)
            ).apply(instance, SoulParticleOptions::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, SoulParticleOptions> STREAM_CODEC = StreamCodec.composite(
            SoulEndpoint.STREAM_CODEC, SoulParticleOptions::from,
            SoulEndpoint.STREAM_CODEC, SoulParticleOptions::to,
            ByteBufCodecs.VAR_INT, SoulParticleOptions::duration,
            ByteBufCodecs.optional(SoundEvent.STREAM_CODEC), SoulParticleOptions::arrivalSound,
            SoulParticleOptions::new
    );

    @Override
    public ParticleType<?> getType()
    {
        return ECParticles.SOUL.get();
    }
}
