package com.wdiscute.echoes.particles;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public abstract class NeedleParticle extends TextureSheetParticle
{
    private boolean stuck = false;

    //direction it points, kept once stuck
    private Vec3 dir;

    //how long it stays after hitting a block
    private int stuckTicks;
    private float length;

    protected NeedleParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet spriteSet, int lifetime, int stuckTicks, float length)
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

        this.lifetime = lifetime;
        this.stuckTicks = stuckTicks;
        this.length = length;

        this.pickSprite(spriteSet);
    }

    public abstract int getTipColor(float partialTicks);

    public abstract int getBackColor(float partialTicks);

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

        //hit a block on any axis, sticks there
        if (Math.abs((this.x - startX) - this.xd) > 1.0E-4 || Math.abs((this.y - startY) - this.yd) > 1.0E-4 || Math.abs((this.z - startZ) - this.zd) > 1.0E-4)
        {
            stuck = true;
            this.xd = 0;
            this.yd = 0;
            this.zd = 0;
            this.lifetime = this.age + stuckTicks;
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

        Vec3 tail = head.subtract(dir.scale(length * scale));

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

        //gradient from the tip into the back
        int tip = getTipColor(partialTicks);
        int back = getBackColor(partialTicks);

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
}
