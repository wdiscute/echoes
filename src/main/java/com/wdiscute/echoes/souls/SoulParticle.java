package com.wdiscute.echoes.souls;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class SoulParticle extends Particle
{
    //ticks of contrail behind the soul
    private static final int TRAIL_LENGTH = 10;

    //game tick of the last arrival sound, one per tick at most
    private static long lastSoundTick;

    private final SoulModel model;
    private final SoulParticleOptions options;

    //burst offset from the start
    private final Vec3 burst;

    private Vec3 from;
    private Vec3 to;

    //past positions, oldest first
    private final List<Vec3> trail = new ArrayList<>();

    private float yaw;
    private float pitch;
    private float yawO;
    private float pitchO;

    protected SoulParticle(ClientLevel level, double x, double y, double z, SoulParticleOptions options, SoulModel model)
    {
        super(level, x, y, z);
        this.model = model;
        this.options = options;
        this.from = new Vec3(x, y, z);
        this.to = options.to().position();
        this.lifetime = options.duration();
        this.hasPhysics = false;
        this.gravity = 0;
        setSize(0.5f, 0.5f);

        //random direction leaning up and away from the target
        Vec3 away = from.subtract(to).multiply(1, 0, 1);
        if (away.lengthSqr() > 1.0E-4)
            away = away.normalize();

        Vec3 dir = new Vec3(this.random.nextGaussian(), Math.abs(this.random.nextGaussian()) + 0.5, this.random.nextGaussian());
        this.burst = dir.normalize().add(away.scale(0.5)).normalize().scale(1.5 + this.random.nextDouble() * 1.5);

        //faces the burst direction from the start
        setRotation(burst);
        yawO = yaw;
        pitchO = pitch;
    }

    @Override
    public void tick()
    {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        yawO = yaw;
        pitchO = pitch;

        trail.add(new Vec3(this.x, this.y, this.z));
        if (trail.size() > TRAIL_LENGTH)
            trail.removeFirst();

        if (this.age++ >= this.lifetime)
        {
            if (this.age == this.lifetime + 1)
                playArrivalSound();

            //contrail catches up with the soul
            if (this.age >= this.lifetime + TRAIL_LENGTH)
                remove();

            return;
        }

        from = options.from().resolve(level, from);
        to = options.to().resolve(level, to);

        //curve from the start through the burst point into the target
        float t = (float) this.age / this.lifetime;
        Vec3 control = from.add(burst);
        Vec3 end = to;

        //aims lower at the camera's own player in first person
        Minecraft mc = Minecraft.getInstance();
        if (options.to().entityId().isPresent() && mc.getCameraEntity() != null && mc.getCameraEntity().getId() == options.to().entityId().get() && mc.options.getCameraType().isFirstPerson())
            end = to.subtract(0, 0.6, 0);

        Vec3 pos = from.scale((1 - t) * (1 - t)).add(control.scale(2 * (1 - t) * t)).add(end.scale(t * t));

        Vec3 moved = pos.subtract(this.x, this.y, this.z);
        if (moved.lengthSqr() > 1.0E-6)
            setRotation(moved);

        setPos(pos.x, pos.y, pos.z);
    }

    private void setRotation(Vec3 direction)
    {
        yaw = SoulModel.yawOf(direction);
        pitch = SoulModel.pitchOf(direction);
    }

    private void playArrivalSound()
    {
        if (options.arrivalSound().isPresent() && level.getGameTime() != lastSoundTick)
        {
            lastSoundTick = level.getGameTime();
            float soundPitch = 0.9f + this.random.nextFloat() * 0.4f;
            level.playLocalSound(to.x, to.y, to.z, options.arrivalSound().get().value(), SoundSource.PLAYERS, 0.3f, soundPitch, false);
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks)
    {
        Vec3 pos = new Vec3(
                Mth.lerp(partialTicks, this.xo, this.x),
                Mth.lerp(partialTicks, this.yo, this.y),
                Mth.lerp(partialTicks, this.zo, this.z)).subtract(camera.getPosition());

        //grows in over the first 4 ticks
        float scale = Mth.clamp((this.age + partialTicks) / 4, 0, 1);

        MultiBufferSource.BufferSource bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();

        //soul, gone once it arrives
        if (this.age <= this.lifetime)
        {
            PoseStack ps = new PoseStack();
            ps.translate(pos.x, pos.y, pos.z);
            model.renderSoul(ps, bufferSource, SoulModel.TEXTURE_LOCATION, Mth.rotLerp(partialTicks, yawO, yaw), Mth.lerp(partialTicks, pitchO, pitch), scale, 1);
        }

        renderTrail(bufferSource.getBuffer(RenderType.debugQuads()), camera.getPosition(), pos, scale, partialTicks);
        bufferSource.endBatch();
    }

    //flat ribbon facing the camera, thins and fades towards the oldest position
    private void renderTrail(VertexConsumer buffer, Vec3 cam, Vec3 head, float scale, float partialTicks)
    {
        //shorter right after spawning
        float length = Mth.clamp(this.age - 1 + partialTicks, 0.1f, TRAIL_LENGTH);

        Vec3 last = head;
        Vec3 lastSide = null;
        float lastStrength = scale;

        for (int i = trail.size() - 1; i >= 0; i--)
        {
            Vec3 point = trail.get(i).subtract(cam);
            float strength = scale * Mth.clamp(1 - (trail.size() - 1 - i + partialTicks) / length, 0, 1);

            if (last.distanceToSqr(point) > 1.0E-6)
            {
                Vec3 side = last.subtract(point).cross(point).normalize().scale(0.1);
                if (lastSide == null)
                    lastSide = side;

                trailVertex(buffer, last.add(lastSide.scale(lastStrength)), lastStrength);
                trailVertex(buffer, last.subtract(lastSide.scale(lastStrength)), lastStrength);
                trailVertex(buffer, point.subtract(side.scale(strength)), strength);
                trailVertex(buffer, point.add(side.scale(strength)), strength);

                last = point;
                lastSide = side;
            }

            lastStrength = strength;
        }
    }

    private void trailVertex(VertexConsumer buffer, Vec3 pos, float strength)
    {
        buffer.addVertex((float) pos.x, (float) pos.y, (float) pos.z).setColor(FastColor.ARGB32.color((int) (strength * 150), 0xA2EFEB));
    }

    //contrail stays visible while the soul is off screen
    @Override
    public AABB getRenderBoundingBox(float partialTicks)
    {
        return AABB.INFINITE;
    }

    @Override
    public ParticleRenderType getRenderType()
    {
        return ParticleRenderType.CUSTOM;
    }

    public static class Provider implements ParticleProvider<SoulParticleOptions>
    {
        private SoulModel model;

        @Nullable
        @Override
        public Particle createParticle(SoulParticleOptions options, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed)
        {
            //baked on first use
            if (model == null)
                model = new SoulModel(Minecraft.getInstance().getEntityModels().bakeLayer(SoulModel.LAYER_LOCATION));

            return new SoulParticle(level, x, y, z, options, model);
        }
    }
}
