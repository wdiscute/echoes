package com.wdiscute.echoes.blocks.casket;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public class CasketRenderer implements BlockEntityRenderer<CasketBlockEntity>
{
    //height of the cube's bottom while floating, in pixels
    public static final float FLOAT_HEIGHT = 3.0F;

    //degrees per tick
    private static final float SPIN_SPEED = 2.0F;

    private final CasketModel model;

    public CasketRenderer(BlockEntityRendererProvider.Context context)
    {
        model = new CasketModel(context.bakeLayer(CasketModel.LAYER_LOCATION));
    }

    @Override
    public void render(CasketBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay)
    {
        if (be.getLevel() == null)
            return;

        //per casket offset so they don't all spin in sync
        double offset = Math.floorMod(be.getBlockPos().asLong() * 31L, 1000L);
        double now = be.getLevel().getGameTime() + partialTick;

        //floating motion is frozen at the moment it opened
        double floatTime = be.openedAt >= 0 ? be.openedAt : now;
        float p = be.openedAt >= 0 ? Mth.clamp((float) ((now - be.openedAt) / CasketBlockEntity.OPEN_TICKS), 0, 1) : 0;

        double t = floatTime + offset;

        //spin slows down to a stop while opening
        float yaw = (float) ((t * SPIN_SPEED) % 360.0) + SPIN_SPEED * CasketBlockEntity.OPEN_TICKS * (p - p * p / 2);

        float bob = (float) Math.sin(t * 0.1) * 0.5F;
        float settle = 1 - easeOutCubic(p);
        float wobbleX = (float) Math.sin(t * 0.07) * 8.0F * settle;
        float wobbleZ = (float) Math.cos(t * 0.05) * 8.0F * settle;
        float gap = (1.0F + (float) Math.sin(t * 0.08) * 0.5F) * settle;

        //falls to the ground first, halves swing open over the whole duration
        float fall = Mth.clamp(p / 0.6F, 0, 1);
        float height = (FLOAT_HEIGHT + bob) * (1 - fall * fall);
        float open = easeOutBack(p);

        render(model, open, gap, height, yaw, wobbleX, wobbleZ, poseStack, bufferSource, packedLight, packedOverlay);
    }

    public static void render(CasketModel model, float open, float gap, float height, float yaw, float wobbleX, float wobbleZ, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay)
    {
        model.setPose(open, gap);

        poseStack.pushPose();

        //rotate around the center of the cube
        poseStack.translate(0.5F, (height + 5.0F) / 16.0F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(wobbleX));
        poseStack.mulPose(Axis.ZP.rotationDegrees(wobbleZ));
        poseStack.translate(0.0F, -5.0F / 16.0F, 0.0F);

        //entity model space, y down with the ground at 24
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.5F, 0.0F);

        model.root.render(poseStack, bufferSource.getBuffer(RenderType.entityCutout(CasketModel.TEXTURE)), packedLight, packedOverlay);
        model.root.render(poseStack, bufferSource.getBuffer(RenderType.eyes(CasketModel.GLOW_TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);

        poseStack.popPose();
    }

    private static float easeOutCubic(float x)
    {
        return 1 - (float) Math.pow(1 - x, 3);
    }

    //overshoots a little then settles
    private static float easeOutBack(float x)
    {
        float c1 = 1.70158F;
        float c3 = c1 + 1;
        return 1 + c3 * (float) Math.pow(x - 1, 3) + c1 * (float) Math.pow(x - 1, 2);
    }

    @Override
    public AABB getRenderBoundingBox(CasketBlockEntity be)
    {
        //halves swing past the block bounds
        return new AABB(be.getBlockPos()).inflate(0.5);
    }
}
