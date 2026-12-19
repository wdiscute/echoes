package com.wdiscute.echoes.entity.misc.rotdrawbolt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.wdiscute.echoes.item.rotdraw.RotdrawModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class RotdrawBoltRenderer extends EntityRenderer<RotdrawBoltEntity>
{
    public RotdrawBoltRenderer(EntityRendererProvider.Context context)
    {
        super(context);
    }

    @Override
    public void render(RotdrawBoltEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight)
    {
        poseStack.pushPose();

        //turn -x to the flight direction
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, entity.yRotO, entity.getYRot()) + 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));

        //the bolt points to +x, flip it and center it
        poseStack.mulPose(Axis.YP.rotationDegrees(180));
        poseStack.translate(-12F / 16, 0, -7F / 16);

        RotdrawModel.render(RotdrawModel.BOLT, poseStack, bufferSource.getBuffer(RenderType.entityCutout(RotdrawModel.TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY, -1);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(RotdrawBoltEntity entity)
    {
        return RotdrawModel.TEXTURE;
    }
}
