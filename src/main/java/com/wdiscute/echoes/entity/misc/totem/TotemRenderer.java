package com.wdiscute.echoes.entity.misc.totem;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

public class TotemRenderer extends EntityRenderer<TotemEntity>
{
    private final ItemRenderer itemRenderer;

    public TotemRenderer(EntityRendererProvider.Context context)
    {
        super(context);
        itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(TotemEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight)
    {
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);

        if (entity.item.isEmpty())
            return;

        float time = entity.tickCount + partialTick;

        poseStack.pushPose();

        //bob up and down and drift a little sideways
        poseStack.translate(
                Math.sin(time * 0.05F) * 0.08F,
                0.6F + Math.sin(time * 0.1F) * 0.1F,
                Math.cos(time * 0.04F) * 0.08F
        );

        //slow spin with a slight tilt
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 3.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(time * 0.07F) * 10.0F));

        itemRenderer.renderStatic(entity.item, ItemDisplayContext.GROUND, packedLight, OverlayTexture.NO_OVERLAY,
                poseStack, bufferSource, entity.level(), entity.getId());

        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(TotemEntity entity)
    {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
