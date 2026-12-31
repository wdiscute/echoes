package com.wdiscute.echoes.entity.misc.aoe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.aoe.AOEStyleRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class AOEEntityRenderer extends EntityRenderer<AOEEntity>
{
    public AOEEntityRenderer(EntityRendererProvider.Context context)
    {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(AOEEntity entity)
    {
        return Echoes.MISSINGNO;
    }

    @Override
    public boolean shouldRender(AOEEntity livingEntity, Frustum camera, double camX, double camY, double camZ)
    {
        return true;
    }

    @Override
    public void render(AOEEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight)
    {
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        if (entity.aoe == null) return;

        poseStack.pushPose();

        //follow linked smoothly instead of snapping to the tick position
        Entity linked = entity.level().getEntity(entity.aoe.linkedEntityId);
        if (linked != null)
        {
            Vec3 offset = entity.aoe.getCenter(linked, partialTick).subtract(entity.getPosition(partialTick));
            poseStack.translate(offset.x, offset.y, offset.z);
        }

        //move up to avoid z fighting with the ground
        poseStack.translate(0, 0.02f, 0);

        new AOEStyleRenderer(entity.aoe, poseStack.last(), buffer, partialTick).render();
        poseStack.popPose();
    }
}