package com.wdiscute.echoes.wisps;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.souls.SoulEndpoint;
import com.wdiscute.echoes.souls.SoulModel;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class WispParticle extends Particle
{
    SoulModel model;
    Entity target;
    int wisp;
    int delay;
    boolean hanging;
    Vec3 lantern;
    Vec3 center;
    float startTime;
    float startAngle;

    float yaw;
    float pitch;
    float yawO;
    float pitchO;

    public WispParticle(ClientLevel level, BlockPos lantern, boolean hanging, Entity target, int wisp)
    {
        super(level, lantern.getX(), lantern.getY(), lantern.getZ());
        this.model = new SoulModel(Minecraft.getInstance().getEntityModels().bakeLayer(SoulModel.LAYER_LOCATION));
        this.target = target;
        this.wisp = wisp;
        this.hanging = hanging;
        this.lantern = Vec3.atLowerCornerOf(lantern);
        this.center = SoulEndpoint.middleOf(target).add(0, 0.4, 0);

        //one after the other
        this.delay = wisp * 3;
        this.lifetime = 100 + delay;

        //reaches the player's side already moving along the circle
        Vec3 toLantern = lantern.getCenter().subtract(center);
        this.startAngle = (float) Math.atan2(toLantern.z, toLantern.x) - Mth.HALF_PI;

        this.hasPhysics = false;
        this.gravity = 0;
        setSize(0.5f, 0.5f);

        //continues from where the lantern's renderer had it
        this.startTime = level.getGameTime() % 24000 + 2;
        Vec3 last = this.lantern.add(WispLanternRenderer.circle(wisp, startTime - 1, hanging));
        Vec3 pos = position();
        setPos(pos.x, pos.y, pos.z);
        this.xo = last.x;
        this.yo = last.y;
        this.zo = last.z;
        this.yaw = SoulModel.yawOf(pos.subtract(last));
        this.pitch = SoulModel.pitchOf(pos.subtract(last));
        this.yawO = yaw;
        this.pitchO = pitch;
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
            remove();
            return;
        }

        center = SoulEndpoint.middleOf(target).add(0, 0.4, 0);

        Vec3 pos = position();
        Vec3 moved = pos.subtract(this.x, this.y, this.z);
        if (moved.lengthSqr() > 1.0E-6)
        {
            yaw = SoulModel.yawOf(moved);
            pitch = SoulModel.pitchOf(moved);
        }

        setPos(pos.x, pos.y, pos.z);

        //trail
        if (this.random.nextInt(8) == 0)
            level.addParticle(ParticleTypes.WAX_ON, pos.x, pos.y, pos.z, 0, 0, 0);
    }

    //0 at the lantern, 1 at the player
    private float leaving(float age)
    {
        return (float) Mth.smoothstep(Mth.clamp((age - delay) / 20, 0, 1));
    }

    //0 at the player, 1 inside the lantern
    private float returning(float age)
    {
        float progress = Mth.clamp((age - delay - 80) / 20, 0, 1);
        return progress * progress;
    }

    private Vec3 position()
    {
        Vec3 circling = lantern.add(WispLanternRenderer.circle(wisp, startTime + this.age, hanging));

        //around the player, 40 ticks per lap
        float angle = startAngle + (this.age - delay) * Mth.TWO_PI / 40;
        float radius = 1.2f + wisp % 3 * 0.15f;
        Vec3 orbit = center.add(Mth.cos(angle) * radius, Mth.sin(angle + wisp) * 0.3, Mth.sin(angle) * radius);

        //middle of the lantern
        Vec3 inside = lantern.add(0.5, 0.25, 0.5);

        return circling.lerp(orbit, leaving(this.age)).lerp(inside, returning(this.age));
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

        //bigger around the player, shrinks into the lantern
        float scale = Mth.lerp(leaving(this.age + partialTicks), 0.3f, 0.5f);
        scale = Mth.lerp(returning(this.age + partialTicks), scale, 0.1f);

        MultiBufferSource.BufferSource bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();
        model.renderSoul(ps, bufferSource, SoulModel.WISP_TEXTURE_LOCATION, Mth.rotLerp(partialTicks, yawO, yaw), Mth.lerp(partialTicks, pitchO, pitch), scale, 1);
        bufferSource.endBatch();
    }

    @Override
    public ParticleRenderType getRenderType()
    {
        return ParticleRenderType.CUSTOM;
    }
}
