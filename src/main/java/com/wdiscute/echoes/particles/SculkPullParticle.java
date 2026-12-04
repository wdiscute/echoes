package com.wdiscute.echoes.particles;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.Nullable;

//spawned at a target with the speed as an offset, starts at target + offset and flies into the target
public class SculkPullParticle extends TextureSheetParticle
{
    private final SpriteSet sprites;

    private final double targetX;
    private final double targetY;
    private final double targetZ;
    private final double offsetX;
    private final double offsetY;
    private final double offsetZ;
    private final float startSize;

    protected SculkPullParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, SpriteSet spriteSet)
    {
        super(level, x + xSpeed, y + ySpeed, z + zSpeed);

        targetX = x;
        targetY = y;
        targetZ = z;
        offsetX = xSpeed;
        offsetY = ySpeed;
        offsetZ = zSpeed;

        this.quadSize = 0.15f + level.getRandom().nextFloat() * 0.1f;
        this.lifetime = level.getRandom().nextInt(10) + 20;

        startSize = quadSize;
        alpha = 0f;

        this.sprites = spriteSet;
        this.setSpriteFromAge(spriteSet);
    }

    @Override
    public void tick()
    {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        age++;

        if (age >= lifetime)
        {
            this.remove();
            return;
        }

        this.setSpriteFromAge(this.sprites);

        //fade in fast
        alpha = Math.min(alpha + 0.2f, 1);

        //slow at first then rush into the target
        float progress = (float) age / lifetime;
        float remaining = 1 - progress * progress;

        this.setPos(
                targetX + offsetX * remaining,
                targetY + offsetY * remaining,
                targetZ + offsetZ * remaining);

        //shrink as it gets close
        quadSize = startSize * (0.3f + remaining * 0.7f);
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
            return new SculkPullParticle(clientLevel, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
        }
    }
}
