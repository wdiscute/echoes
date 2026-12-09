package com.wdiscute.echoes.particles;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.Nullable;

public class SculkSoulParticle extends RisingParticle
{
    private final SpriteSet sprites;

    protected SculkSoulParticle(ClientLevel level, double x, double y, double z, int lifetime, SpriteSet sprites)
    {
        super(level, x, y, z, 0, 0, 0);
        this.sprites = sprites;
        this.scale(1.5f);
        this.setAlpha(1);
        this.lifetime = lifetime;
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick()
    {
        super.tick();
        this.setSpriteFromAge(sprites);
    }

    //glows like vanilla sculk soul
    @Override
    public int getLightColor(float partialTick)
    {
        return 240;
    }

    @Override
    public ParticleRenderType getRenderType()
    {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType>
    {
        private final SpriteSet spriteSet;

        public Provider(SpriteSet spriteSet)
        {
            this.spriteSet = spriteSet;
        }

        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientLevel, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed)
        {
            //xSpeed is the lifetime in ticks, defaults to 20
            int lifetime = xSpeed > 0 ? (int) xSpeed : 20;
            return new SculkSoulParticle(clientLevel, x, y, z, lifetime, this.spriteSet);
        }
    }
}
