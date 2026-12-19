package com.wdiscute.echoes.registry;

import com.mojang.serialization.MapCodec;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.souls.SoulParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public interface ECParticles
{
    DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE, Echoes.MOD_ID);

    Supplier<SimpleParticleType> SCULK =
            PARTICLE_TYPES.register("sculk", () -> new SimpleParticleType(true));

    Supplier<SimpleParticleType> SCULK_PULL =
            PARTICLE_TYPES.register("sculk_pull", () -> new SimpleParticleType(true));

    Supplier<SimpleParticleType> SCULK_STAR =
            PARTICLE_TYPES.register("sculk_star", () -> new SimpleParticleType(true));

    Supplier<SimpleParticleType> SCULK_SOUL =
            PARTICLE_TYPES.register("sculk_soul", () -> new SimpleParticleType(true));

    Supplier<SimpleParticleType> LACERATE_NEEDLE =
            PARTICLE_TYPES.register("lacerate_needle", () -> new SimpleParticleType(true));

    Supplier<SimpleParticleType> FORGE_SPARK =
            PARTICLE_TYPES.register("forge_spark", () -> new SimpleParticleType(true));

    Supplier<SimpleParticleType> CONFETTI =
            PARTICLE_TYPES.register("confetti", () -> new SimpleParticleType(true));

    Supplier<SimpleParticleType> BARRIER_SHARD =
            PARTICLE_TYPES.register("barrier_shard", () -> new SimpleParticleType(true));

    Supplier<ParticleType<SoulParticleOptions>> SOUL =
            PARTICLE_TYPES.register("soul", () -> new ParticleType<SoulParticleOptions>(true)
            {
                @Override
                public MapCodec<SoulParticleOptions> codec()
                {
                    return SoulParticleOptions.CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, SoulParticleOptions> streamCodec()
                {
                    return SoulParticleOptions.STREAM_CODEC;
                }
            });

     static void register(IEventBus eventBus)
    {
        PARTICLE_TYPES.register(eventBus);
    }

}
