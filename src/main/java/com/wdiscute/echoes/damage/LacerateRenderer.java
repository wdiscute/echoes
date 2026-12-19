package com.wdiscute.echoes.damage;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.wdiscute.echoes.registry.ECDataAttachments;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public class LacerateRenderer
{
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    //pose stack is at the entity's feet, unrotated
    public static void render(LivingEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffer)
    {
        if (!entity.hasData(ECDataAttachments.LACERATE)) return;

        int stacks = Math.min(Lacerate.getStacks(entity), 12);
        if (stacks <= 0) return;

        float time = entity.tickCount + partialTick;
        float length = entity.getBbWidth() * 0.5F + 0.15F;
        float width = 0.03F;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() * 0.6, 0);
        //turns with the body
        poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot)));

        for (int i = 0; i < stacks; i++)
        {
            //each shard fades between the two colors, offset so they shimmer
            float progress = Math.abs(Mth.sin(time * 0.05F + i * 0.6F));
            int color = FastColor.ARGB32.lerp(progress, 0xFFBEB0EB, 0xFF5D8FD4);

            poseStack.pushPose();
            //spread around the mob at different tilts
            poseStack.mulPose(Axis.YP.rotationDegrees(i * 137.5F));
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.sin(i * 2.1F) * 35));
            //slightly off center
            poseStack.translate(Mth.sin(i * 1.7F) * 0.15F, Mth.cos(i * 1.3F) * 0.2F, 0);

            PoseStack.Pose pose = poseStack.last();

            //flat shard
            vertex(vc, pose, 0, 0, length, color);
            vertex(vc, pose, width, 0, length - 0.06F, color);
            vertex(vc, pose, 0, 0, -length, color);
            vertex(vc, pose, -width, 0, length - 0.06F, color);

            //upright shard
            vertex(vc, pose, 0, 0, length, color);
            vertex(vc, pose, 0, width, length - 0.06F, color);
            vertex(vc, pose, 0, 0, -length, color);
            vertex(vc, pose, 0, -width, length - 0.06F, color);

            poseStack.popPose();
        }

        poseStack.popPose();
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, int color)
    {
        vc.addVertex(pose, x, y, z)
                .setColor(color)
                .setUv(0, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0, 1, 0);
    }
}
