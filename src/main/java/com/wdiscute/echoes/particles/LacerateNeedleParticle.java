package com.wdiscute.echoes.particles;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class LacerateNeedleParticle extends NeedleParticle
{
    protected LacerateNeedleParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet spriteSet)
    {
        super(level, x, y, z, xd, yd, zd, spriteSet, 40, 30, 0.35f);
    }

    //prisma gradient, light at the tip into the darker blue at the back
    @Override
    public int getTipColor(float partialTicks)
    {
        return 0xFFBEB0EB;
    }

    @Override
    public int getBackColor(float partialTicks)
    {
        return 0xFF5D8FD4;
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
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed)
        {
            //random throw speed in the given direction
            RandomSource random = level.getRandom();
            Vec3 dir = new Vec3(xSpeed, ySpeed, zSpeed);
            if (dir.lengthSqr() < 1.0E-8)
                dir = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian());

            //leans upwards so they arc out
            dir = dir.normalize().add(0, 0.35, 0).normalize().scale(0.6 + random.nextDouble() * 0.3);

            return new LacerateNeedleParticle(level, x, y, z, dir.x, dir.y, dir.z, this.spriteSet);
        }
    }
}
