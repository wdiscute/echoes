package com.wdiscute.echoes.entity.misc.heart;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class SculkHeartRenderer extends EntityRenderer<SculkHeartEntity>
{
    public HeartModel heartModel;
    public HeartCoreModel coreModel;

    public SculkHeartRenderer(EntityRendererProvider.Context context)
    {
        super(context);
        heartModel = new HeartModel(context.getModelSet().bakeLayer(HeartModel.LAYER_LOCATION));
        coreModel = new HeartCoreModel(context.getModelSet().bakeLayer(HeartCoreModel.LAYER_LOCATION));
    }

    @Override
    public void render(SculkHeartEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight)
    {
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);

        //tendrils sway and sink during closing
        float closing = entity.getEntityData().get(SculkHeartEntity.CLOSING);
        if (closing > 0)
            closing += partialTick;

        heartModel.animate(entity.tickCount + partialTick, closing);

        //heart
        poseStack.pushPose();
        poseStack.translate(0, 1.3, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(entity.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(180));
        poseStack.mulPose(Axis.YP.rotationDegrees(180));

        heartModel.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityCutout(HeartModel.TEXTURE_LOCATION)),
                packedLight, OverlayTexture.NO_OVERLAY, -1);

        poseStack.popPose();

        //core spin
        float spin = Mth.lerp(partialTick, entity.coreSpinO, entity.coreSpin);

        poseStack.pushPose();
        poseStack.translate(0, SculkHeartEntity.CORE_HEIGHT, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.mulPose(Axis.XP.rotationDegrees(spin * 0.7f));
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin * 0.45f));

        coreModel.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityCutout(HeartModel.TEXTURE_LOCATION)),
                packedLight, OverlayTexture.NO_OVERLAY, -1);

        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(SculkHeartEntity entity)
    {
        return HeartModel.TEXTURE_LOCATION;
    }
}