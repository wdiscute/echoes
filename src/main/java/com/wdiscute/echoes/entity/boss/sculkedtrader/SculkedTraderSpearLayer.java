package com.wdiscute.echoes.entity.boss.sculkedtrader;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

public class SculkedTraderSpearLayer extends RenderLayer<SculkedTraderEntity, SculkedTraderModel>
{
    public SculkedTraderSpearLayer(RenderLayerParent<SculkedTraderEntity, SculkedTraderModel> renderer)
    {
        super(renderer);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource bufferSource, int packedLight, SculkedTraderEntity entity, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch)
    {
        if (entity.isInvisible()) return;

        ps.pushPose();
        getParentModel().translateToSpear(ps);

        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(ResourceLocation.withDefaultNamespace("textures/misc/white.png")));
        SculkedTraderSpear.render(ps.last(), buffer, packedLight, LivingEntityRenderer.getOverlayCoords(entity, 0));

        ps.popPose();
    }
}
