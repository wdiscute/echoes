package com.wdiscute.echoes.particles;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class ForgeSparkParticle extends TextureSheetParticle
{
    private boolean stuck = false;

    //confetti uses one prisma color
    private boolean confetti = false;
    private int color = 0xFFFFFFFF;

    //direction it points, kept once stuck
    private Vec3 dir;

    protected ForgeSparkParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet spriteSet)
    {
        super(level, x, y, z);

        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.dir = new Vec3(xd, yd, zd).normalize();

        //no drag, only gravity
        this.friction = 1;
        this.gravity = 0.8f;
        this.hasPhysics = true;
        setSize(0.05f, 0.05f);

        this.lifetime = 20;

        this.pickSprite(spriteSet);
    }

    @Override
    public void tick()
    {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        if (this.age++ >= this.lifetime)
        {
            this.remove();
            return;
        }

        if (stuck) return;

        this.yd -= 0.04 * this.gravity;

        double startX = this.x;
        double startY = this.y;
        double startZ = this.z;
        this.dir = new Vec3(this.xd, this.yd, this.zd).normalize();

        this.move(this.xd, this.yd, this.zd);

        //hit a block on any axis, sticks there for 10 ticks
        if (Math.abs((this.x - startX) - this.xd) > 1.0E-4 || Math.abs((this.y - startY) - this.yd) > 1.0E-4 || Math.abs((this.z - startZ) - this.zd) > 1.0E-4)
        {
            stuck = true;
            this.xd = 0;
            this.yd = 0;
            this.zd = 0;
            this.lifetime = this.age + 10;
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks)
    {
        Vec3 cam = camera.getPosition();
        Vec3 head = new Vec3(
                Mth.lerp(partialTicks, this.xo, this.x),
                Mth.lerp(partialTicks, this.yo, this.y),
                Mth.lerp(partialTicks, this.zo, this.z));

        //shrinks away over the last 8 ticks
        float left = this.lifetime - (this.age + partialTicks);
        float scale = Mth.clamp(left / 8, 0, 1);
        if (scale <= 0) return;

        Vec3 tail = head.subtract(dir.scale(0.2f * scale));

        //flat strip along the needle, turned to face the camera
        Vec3 side = dir.cross(head.subtract(cam));
        if (side.lengthSqr() < 1.0E-8) return;
        side = side.normalize().scale(0.035f * scale / 2);

        Vec3 h = head.subtract(cam);
        Vec3 t = tail.subtract(cam);

        float u0 = getU0();
        float u1 = getU1();
        float v0 = getV0();
        float v1 = getV1();
        int light = getLightColor(partialTicks);

        //hot orange-yellow, cooling to dark red over its life
        float cooled = Mth.clamp((this.age + partialTicks) / this.lifetime, 0, 1);
        int tip = FastColor.ARGB32.lerp(cooled, 0xFFFFE066, 0xFF6B1010);
        int back = FastColor.ARGB32.lerp(cooled, 0xFFFF7A1A, 0xFF3A0808);

        //confetti, one color with a darker tail
        if (confetti)
        {
            tip = color;
            back = FastColor.ARGB32.lerp(0.3f, color, 0xFF000000);
        }

        //front and back faces
        vertex(buffer, h.add(side), u1, v0, tip, light);
        vertex(buffer, h.subtract(side), u0, v0, tip, light);
        vertex(buffer, t.subtract(side), u0, v1, back, light);
        vertex(buffer, t.add(side), u1, v1, back, light);

        vertex(buffer, t.add(side), u1, v1, back, light);
        vertex(buffer, t.subtract(side), u0, v1, back, light);
        vertex(buffer, h.subtract(side), u0, v0, tip, light);
        vertex(buffer, h.add(side), u1, v0, tip, light);
    }

    private static void vertex(VertexConsumer buffer, Vec3 pos, float u, float v, int color, int light)
    {
        buffer.addVertex((float) pos.x, (float) pos.y, (float) pos.z).setUv(u, v).setColor(color).setLight(light);
    }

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
