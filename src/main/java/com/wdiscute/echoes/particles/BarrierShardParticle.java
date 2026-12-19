package com.wdiscute.echoes.particles;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.blocks.pane.PrismaPaneRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class BarrierShardParticle extends TextureSheetParticle
{
    //triangle corners around the center
    private final Vector3f a;
    private final Vector3f b;
    private final Vector3f c;

    private final Quaternionf start;
    private final Vector3f axis;
    private float spinSpeed;
    private float angle = 0;
    private float oAngle = 0;

    private final int color;
    private final int shine;

    protected BarrierShardParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet spriteSet)
    {
        super(level, x, y, z);

        this.xd = xd;
        this.yd = yd;
        this.zd = zd;

        //floats off and slows down, no gravity
        this.friction = 0.9f;
        this.gravity = 0;
        this.hasPhysics = false;

        RandomSource random = level.getRandom();
        this.lifetime = 30 + random.nextInt(20);

        //random jagged triangle
        float size = 0.08f + random.nextFloat() * 0.12f;
        this.a = new Vector3f(0, size, 0);
        this.b = new Vector3f(-size * (0.4f + random.nextFloat() * 0.6f), -size * random.nextFloat(), 0);
        this.c = new Vector3f(size * (0.4f + random.nextFloat() * 0.6f), -size * random.nextFloat(), 0);

        this.start = new Quaternionf().rotateXYZ(random.nextFloat() * Mth.TWO_PI, random.nextFloat() * Mth.TWO_PI, random.nextFloat() * Mth.TWO_PI);
        this.axis = new Vector3f(random.nextFloat() - 0.5f, random.nextFloat() - 0.5f, random.nextFloat() - 0.5f).normalize();
        this.spinSpeed = 0.2f + random.nextFloat() * 0.3f;

        //same prisma gradient as the barrier, with a lighter tip
        int[] rgb = PrismaPaneRenderer.getVertexColor(x, y, z, 0xFFbeb0eb, 0xFF5d8fd4);
        this.color = FastColor.ARGB32.color(255, rgb[0], rgb[1], rgb[2]);
        this.shine = FastColor.ARGB32.lerp(0.5f, color, 0xFFFFFFFF);

        this.pickSprite(spriteSet);
    }

    @Override
    public void tick()
    {
        super.tick();

        //spin slows down with the drift
        oAngle = angle;
        angle += spinSpeed;
        spinSpeed *= 0.95f;
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks)
    {
        //fades and shrinks over the last 10 ticks
        float left = this.lifetime - (this.age + partialTicks);
        float fade = Mth.clamp(left / 10, 0, 1);
        if (fade <= 0) return;

        Vec3 cam = camera.getPosition();
        float x = (float) (Mth.lerp(partialTicks, this.xo, this.x) - cam.x);
        float y = (float) (Mth.lerp(partialTicks, this.yo, this.y) - cam.y);
        float z = (float) (Mth.lerp(partialTicks, this.zo, this.z) - cam.z);

        Quaternionf rot = new Quaternionf(start).rotateAxis(Mth.lerp(partialTicks, oAngle, angle), axis);
        Vector3f pa = rot.transform(new Vector3f(a)).mul(fade).add(x, y, z);
        Vector3f pb = rot.transform(new Vector3f(b)).mul(fade).add(x, y, z);
        Vector3f pc = rot.transform(new Vector3f(c)).mul(fade).add(x, y, z);

        int alpha = (int) (fade * 220);
        int tip = FastColor.ARGB32.color(alpha, shine);
        int body = FastColor.ARGB32.color(alpha, color);

        float u0 = getU0();
        float u1 = getU1();
        float v0 = getV0();
        float v1 = getV1();
        int light = getLightColor(partialTicks);

        //both windings so it shows from either side
        vertex(buffer, pa, u0, v0, tip, light);
        vertex(buffer, pb, u0, v1, body, light);
        vertex(buffer, pc, u1, v1, body, light);
        vertex(buffer, pc, u1, v1, body, light);

        vertex(buffer, pc, u1, v1, body, light);
        vertex(buffer, pb, u0, v1, body, light);
        vertex(buffer, pa, u0, v0, tip, light);
        vertex(buffer, pa, u0, v0, tip, light);
    }

    private static void vertex(VertexConsumer buffer, Vector3f pos, float u, float v, int color, int light)
    {
        buffer.addVertex(pos.x, pos.y, pos.z).setUv(u, v).setColor(color).setLight(light);
    }

    @Override
    protected int getLightColor(float partialTick)
    {
        return 15728880;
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
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed)
        {
            return new BarrierShardParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
        }
    }
}
