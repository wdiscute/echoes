package com.wdiscute.echoes.damage;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.wdiscute.echoes.registry.ECDataAttachments;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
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

    private static ModelPart cube;

    private static ModelPart getCube()
    {
        if (cube == null)
        {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("cube", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-1, -1, -1, 2, 2, 2), PartPose.ZERO);
            cube = LayerDefinition.create(mesh, 16, 16).bakeRoot().getChild("cube");
        }
        return cube;
    }

    //pose stack is at the entity's feet, unrotated
    public static void render(LivingEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffer)
    {
        if (!entity.hasData(ECDataAttachments.LACERATE)) return;

        int stacks = Math.min(Lacerate.getStacks(entity), 12);
        if (stacks <= 0) return;

        float time = entity.tickCount + partialTick;
        double radius = entity.getBbWidth() * 0.8 + 0.25;
        double y = entity.getBbHeight() * 0.6;

        for (int i = 0; i < stacks; i++)
        {
            double angle = time * 0.08 + i * Math.PI * 2 / stacks;
            float bob = (float) Math.sin(time * 0.1 + i) * 0.08F;

            //each cube fades between the two colors, offset so the ring shimmers
            float progress = Math.abs(Mth.sin(time * 0.05F + i * 0.6F));
            int color = FastColor.ARGB32.lerp(progress, 0xFFBEB0EB, 0xFF5D8FD4);

            poseStack.pushPose();
            poseStack.translate(Math.cos(angle) * radius, y + bob, Math.sin(angle) * radius);
            poseStack.mulPose(Axis.YP.rotationDegrees(time * 6 + i * 40));
            poseStack.mulPose(Axis.ZP.rotationDegrees(45));
            poseStack.mulPose(Axis.XP.rotationDegrees(45));
            getCube().render(poseStack, buffer.getBuffer(RenderType.entityCutout(TEXTURE)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
            poseStack.popPose();
        }
    }
}
