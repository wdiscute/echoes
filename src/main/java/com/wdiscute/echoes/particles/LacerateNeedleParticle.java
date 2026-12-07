package com.wdiscute.echoes.particles;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class LacerateNeedleParticle extends TextureSheetParticle
{
    private boolean stuck = false;

    //direction it points, kept once stuck
    private Vec3 dir;

    protected LacerateNeedleParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet spriteSet)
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

        this.lifetime = 40;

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

        //hit a block on any axis, sticks there for 30 ticks
        if (Math.abs((this.x - startX) - this.xd) > 1.0E-4 || Math.abs((this.y - startY) - this.yd) > 1.0E-4 || Math.abs((this.z - startZ) - this.zd) > 1.0E-4)
        {
            stuck = true;
            this.xd = 0;
            this.yd = 0;
            this.zd = 0;
            this.lifetime = this.age + 30;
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

        Vec3 tail = head.subtract(dir.scale(0.35f * scale));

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

        //prisma gradient, light at the tip into the darker blue at the back
        int tip = 0xFFBEB0EB;
        int back = 0xFF5D8FD4;

        //both windings so it shows from either side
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

            //leans upwards so they arc out
            dir = dir.normalize().add(0, 0.35, 0).normalize().scale(0.6 + random.nextDouble() * 0.3);

            return new LacerateNeedleParticle(level, x, y, z, dir.x, dir.y, dir.z, this.spriteSet);
        }
    }
}
