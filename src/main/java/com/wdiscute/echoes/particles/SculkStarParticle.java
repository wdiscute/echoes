package com.wdiscute.echoes.particles;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.Nullable;

public class SculkStarParticle extends TextureSheetParticle
{
    protected SculkStarParticle(ClientLevel level, double x, double y, double z, int lifetime, SpriteSet spriteSet)
    {
        super(level, x, y, z);

        //sits still where it was spawned
        this.xd = 0;
        this.yd = 0;
        this.zd = 0;
        this.gravity = 0;
        this.hasPhysics = false;

        this.quadSize = 0.15f;
        this.lifetime = lifetime;

        this.pickSprite(spriteSet);
    }

    @Override
    public void tick()
    {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        if (this.age++ >= this.lifetime)
            this.remove();
    }

    //shrinks to nothing over its lifetime
    @Override
    public float getQuadSize(float partialTick)
    {
        float progress = (this.age + partialTick) / this.lifetime;
        return this.quadSize * Math.max(0, 1 - progress);
    }

    //glows like sculk
    @Override
    protected int getLightColor(float partialTick)
    {
        return 15728880;
    }

    @Override
    public ParticleRenderType getRenderType()
    {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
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
            return new SculkStarParticle(clientLevel, x, y, z, lifetime, this.spriteSet);
        }
    }
}
