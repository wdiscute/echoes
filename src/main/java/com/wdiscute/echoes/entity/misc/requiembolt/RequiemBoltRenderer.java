package com.wdiscute.echoes.entity.misc.requiembolt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.wdiscute.echoes.item.requiem.RequiemItemRenderer;
import com.wdiscute.echoes.item.requiem.RequiemModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class RequiemBoltRenderer extends EntityRenderer<RequiemBoltEntity>
{
    private final RequiemModel model;

    public RequiemBoltRenderer(EntityRendererProvider.Context context)
    {
        super(context);
        model = new RequiemModel(context.bakeLayer(RequiemModel.LAYER_LOCATION));
    }

    @Override
    public void render(RequiemBoltEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight)
    {
        poseStack.pushPose();

        //the bolt part points to -x, turn it to the flight direction
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, entity.yRotO, entity.getYRot()) + 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));

        model.bolt.render(poseStack, bufferSource.getBuffer(RenderType.eyes(RequiemModel.TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY, RequiemItemRenderer.BOLT_COLOR);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(RequiemBoltEntity entity)
    {
        return RequiemModel.TEXTURE;
    }
}
