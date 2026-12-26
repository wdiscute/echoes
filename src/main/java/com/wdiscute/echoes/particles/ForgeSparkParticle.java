package com.wdiscute.echoes.particles;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class ForgeSparkParticle extends NeedleParticle
{
    //confetti uses one prisma color
    private boolean confetti = false;
    private int color = 0xFFFFFFFF;

    protected ForgeSparkParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet spriteSet)
    {
        super(level, x, y, z, xd, yd, zd, spriteSet, 20, 10, 0.2f);
    }

    //hot orange-yellow, cooling to dark red over its life
    @Override
    public int getTipColor(float partialTicks)
    {
        if (confetti) return color;

        return FastColor.ARGB32.lerp(getCooled(partialTicks), 0xFFFFE066, 0xFF6B1010);
    }

    @Override
    public int getBackColor(float partialTicks)
    {
        //darker tail
        if (confetti) return FastColor.ARGB32.lerp(0.3f, color, 0xFF000000);

        return FastColor.ARGB32.lerp(getCooled(partialTicks), 0xFFFF7A1A, 0xFF3A0808);
    }

    private float getCooled(float partialTicks)
    {
        return Mth.clamp((this.age + partialTicks) / this.lifetime, 0, 1);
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

            //leans upwards
            dir = dir.normalize().add(0, 0.6, 0).normalize().scale(0.3 + random.nextDouble() * 0.2);

            return new ForgeSparkParticle(level, x, y, z, dir.x, dir.y, dir.z, this.spriteSet);
        }
    }

    public static class ConfettiProvider implements ParticleProvider<SimpleParticleType>
    {
        private final SpriteSet spriteSet;

        public ConfettiProvider(SpriteSet spriteSet)
        {
            this.spriteSet = spriteSet;
        }

        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed)
        {
            //spread around the given direction
            RandomSource random = level.getRandom();
            Vec3 dir = new Vec3(xSpeed + random.nextGaussian() * 0.4, ySpeed + random.nextGaussian() * 0.4, zSpeed + random.nextGaussian() * 0.4);
            dir = dir.normalize().scale(0.2 + random.nextDouble() * 0.2);

            ForgeSparkParticle particle = new ForgeSparkParticle(level, x, y, z, dir.x, dir.y, dir.z, this.spriteSet);
            particle.confetti = true;
            particle.gravity = 0.4f;
            particle.lifetime = 30 + random.nextInt(15);

            //lavender, blue, cyan, pink or gold
            int pick = random.nextInt(5);
            if (pick == 0)
                particle.color = 0xFFBEB0EB;
            else if (pick == 1)
                particle.color = 0xFF8FB2F0;
            else if (pick == 2)
                particle.color = 0xFF8FE3F0;
            else if (pick == 3)
                particle.color = 0xFFF0B0D8;
            else
                particle.color = 0xFFFFD866;

            return particle;
        }
    }
}
