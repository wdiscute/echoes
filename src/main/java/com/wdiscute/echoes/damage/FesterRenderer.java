package com.wdiscute.echoes.damage;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.registry.ECDataAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public class FesterRenderer
{
    //pose stack is at the entity's feet, unrotated
    public static void render(LivingEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light)
    {
        if (!entity.hasData(ECDataAttachments.FESTER)) return;

        Fester fester = entity.getData(ECDataAttachments.FESTER);
        float time = entity.tickCount + partialTick;

        //tendrils, active and glowing the last second before it pays out
        String texture = "block/fester_tendril_inactive";
        if (fester.end() - entity.level().getGameTime() <= 20)
        {
            texture = "block/fester_tendril_active";
            light = LightTexture.FULL_BRIGHT;
        }

        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(Echoes.rl(texture));
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));

        //more and bigger tendrils as damage is stored
        int count = 2 + Math.min(Math.round(fester.stored() / 8), 4);
        float size = 0.5F + Math.min(fester.stored(), 40) / 40 * 0.3F;

        poseStack.pushPose();
        //turns with the body
        poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot)));

        for (int i = 0; i < count; i++)
        {
            poseStack.pushPose();

            //spread around the body at different heights
            poseStack.mulPose(Axis.YP.rotationDegrees(i * 137.5F));
            poseStack.translate(entity.getBbWidth() * 0.2F, entity.getBbHeight() * (0.35F + Mth.frac(i * 0.618F) * 0.5F), 0);

            //sticks out mostly sideways at different tilts and sways
            poseStack.mulPose(Axis.ZP.rotationDegrees(-90 + Mth.sin(i * 2.1F) * 35 + Mth.sin(time * 0.15F + i * 1.3F) * 10));

            //crossed planes like the sensor
            poseStack.mulPose(Axis.YP.rotationDegrees(45));
            plane(vc, poseStack.last(), sprite, size, light);
            poseStack.mulPose(Axis.YP.rotationDegrees(90));
            plane(vc, poseStack.last(), sprite, size, light);

            poseStack.popPose();
        }

        poseStack.popPose();
    }

    //upright plane, half as wide as it's tall, its bottom quarter sunk into the body
    private static void plane(VertexConsumer vc, PoseStack.Pose pose, TextureAtlasSprite sprite, float size, int light)
    {
        float u1 = sprite.getU(4F / 16);
        float u2 = sprite.getU(12F / 16);
        float v1 = sprite.getV(0);
        float v2 = sprite.getV(1);

        vertex(vc, pose, -size / 4, size * 0.75F, u1, v1, light);
        vertex(vc, pose, -size / 4, -size * 0.25F, u1, v2, light);
        vertex(vc, pose, size / 4, -size * 0.25F, u2, v2, light);
        vertex(vc, pose, size / 4, size * 0.75F, u2, v1, light);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float u, float v, int light)
    {
        vc.addVertex(pose, x, y, 0)
                .setColor(-1)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0, 0, 1);
    }
}
