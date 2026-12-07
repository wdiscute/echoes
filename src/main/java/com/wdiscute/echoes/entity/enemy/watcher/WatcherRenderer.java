package com.wdiscute.echoes.entity.enemy.watcher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class WatcherRenderer extends LivingEntityRenderer<WatcherEntity, WatcherModel>
{
    public WatcherRenderer(EntityRendererProvider.Context context)
    {
        super(context, new WatcherModel(context.bakeLayer(WatcherModel.LAYER_LOCATION)), 0.4f);
    }

    @Override
    public ResourceLocation getTextureLocation(WatcherEntity entity)
    {
        return ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    }

    @Override
    public boolean shouldRender(WatcherEntity entity, Frustum camera, double camX, double camY, double camZ)
    {
        //the beam reaches outside the bounding box
        if (entity.state != WatcherEntity.State.IDLE) return true;
        return super.shouldRender(entity, camera, camX, camY, camZ);
    }

    @Override
    public void render(WatcherEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight)
    {
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        renderBeam(entity, partialTick, poseStack, buffer.getBuffer(RenderType.debugQuads()));
    }

    //full bright
    @Override
    protected int getBlockLightLevel(WatcherEntity entity, BlockPos pos)
    {
        return 15;
    }

    //no tipping over when dying
    @Override
    protected float getFlipDegrees(WatcherEntity entity)
    {
        return 0;
    }

    @Override
    protected void scale(WatcherEntity entity, PoseStack poseStack, float partialTick)
    {
        if (entity.deathTime > 0)
        {
            //shrinks around the cube's middle
            float scale = 1 - Math.min(1, (entity.deathTime + partialTick) / 20f);
            poseStack.translate(0, -0.5, 0);
            poseStack.scale(scale, scale, scale);
            poseStack.translate(0, 0.5, 0);
        }
    }

    private void renderBeam(WatcherEntity entity, float partialTick, PoseStack poseStack, VertexConsumer vc)
    {
        if (entity.state == WatcherEntity.State.IDLE) return;

        Vec3 origin = entity.getPosition(partialTick);
        Vec3 start = origin.add(0, entity.getEyeHeight(), 0);
        Vec3 end;

        float width;
        int alpha;
        int color;

        if (entity.state == WatcherEntity.State.CHARGING)
        {
            //trails behind the target out to full range
            end = entity.clipBeam(entity.aimO.lerp(entity.aim, partialTick));

            //white when it starts, fully pink right as it locks
            float progress = Math.min(1, (entity.stateTicks + partialTick) / WatcherEntity.CHARGE_TICKS);
            color = FastColor.ARGB32.lerp(progress, 0xFFFFFFFF, 0xFFFF7BEF);
            width = 0.08f + 0.04f * progress;
            alpha = 220;
        }
        else if (entity.state == WatcherEntity.State.LOCKED)
        {
            //slides onto the server's aim
            end = entity.clipBeam(entity.aimO.lerp(entity.aim, partialTick));

            //pink when it locks, blue right as it shoots
            float progress = Math.min(1, (entity.stateTicks + partialTick) / WatcherEntity.LOCK_TICKS);
            color = FastColor.ARGB32.lerp(progress, 0xFFFF7BEF, 0xFF4FA8FF);
            width = 0.12f;
            alpha = 235;
        }
        else
        {
            //flash that fades out after firing
            end = entity.beamEnd;
            float fade = 1 - Math.min(1, (entity.stateTicks + partialTick) / WatcherEntity.FIRED_TICKS);
            width = 0.4f * fade;
            alpha = (int) (255 * fade);
            color = 0xFFFFFF;
        }

        if (width <= 0 || alpha <= 0) return;

        //ribbon that always faces the camera
        Vec3 cam = entityRenderDispatcher.camera.getPosition();
        Vec3 dir = end.subtract(start);
        Vec3 toCam = cam.subtract(start.add(dir.scale(0.5)));
        Vec3 side = dir.cross(toCam);

        //fallback sideways direction when looking straight down the beam
        if (side.lengthSqr() < 1.0E-6)
            side = dir.cross(Math.abs(dir.normalize().y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0));
        side = side.normalize().scale(width / 2);

        //vertices are relative to the entity render origin
        Vec3 a = start.subtract(origin).add(side);
        Vec3 b = start.subtract(origin).subtract(side);
        Vec3 c = end.subtract(origin).subtract(side);
        Vec3 d = end.subtract(origin).add(side);

        Matrix4f m = poseStack.last().pose();
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int bl = color & 0xFF;

        vc.addVertex(m, (float) a.x, (float) a.y, (float) a.z).setColor(r, g, bl, alpha);
        vc.addVertex(m, (float) b.x, (float) b.y, (float) b.z).setColor(r, g, bl, alpha);
        vc.addVertex(m, (float) c.x, (float) c.y, (float) c.z).setColor(r, g, bl, alpha);
        vc.addVertex(m, (float) d.x, (float) d.y, (float) d.z).setColor(r, g, bl, alpha);
    }
}
