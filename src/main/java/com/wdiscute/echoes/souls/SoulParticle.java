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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class SoulParticle extends Particle
{
    //game tick of the last arrival sound, one per tick at most
    private static long lastSoundTick;

    private final SoulModel model;
    private final SoulParticleOptions options;

    //burst offset from the start
    private final Vec3 burst;

    private Vec3 from;
    private Vec3 to;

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

        if (this.age++ >= this.lifetime)
        {
            arrive();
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

        //trail
        if (this.random.nextInt(4) == 0)
            level.addParticle(ParticleTypes.SOUL, pos.x, pos.y, pos.z, 0, 0, 0);
    }

    private void setRotation(Vec3 direction)
    {
        yaw = SoulModel.yawOf(direction);
        pitch = SoulModel.pitchOf(direction);
    }

    private void arrive()
    {
        if (options.arrivalSound().isPresent() && level.getGameTime() != lastSoundTick)
        {
            lastSoundTick = level.getGameTime();
            float soundPitch = 0.9f + this.random.nextFloat() * 0.4f;
            level.playLocalSound(to.x, to.y, to.z, options.arrivalSound().get().value(), SoundSource.PLAYERS, 0.3f, soundPitch, false);
        }

        remove();
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks)
    {
        Vec3 cam = camera.getPosition();
        PoseStack ps = new PoseStack();
        ps.translate(
                Mth.lerp(partialTicks, this.xo, this.x) - cam.x,
                Mth.lerp(partialTicks, this.yo, this.y) - cam.y,
                Mth.lerp(partialTicks, this.zo, this.z) - cam.z);

        //grows in over the first 4 ticks
        float scale = Mth.clamp((this.age + partialTicks) / 4, 0, 1);

        MultiBufferSource.BufferSource bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();
        model.renderSoul(ps, bufferSource, Mth.rotLerp(partialTicks, yawO, yaw), Mth.lerp(partialTicks, pitchO, pitch), scale, 1);
        bufferSource.endBatch();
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
