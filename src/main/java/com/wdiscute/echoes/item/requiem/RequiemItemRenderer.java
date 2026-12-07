package com.wdiscute.echoes.item.requiem;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.wdiscute.echoes.item.QueensRequiemItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class RequiemItemRenderer extends BlockEntityWithoutLevelRenderer
{
    public static final int FRAME_COLOR = 0xFF07323B;
    public static final int LIMB_COLOR = 0xFF4D9A96;
    public static final int BOLT_COLOR = 0xFFA2EFEB;
    public static final int CUBE_COLOR = 0xFF67B4B0;
    public static final int OUTLINE_COLOR = 0xFFA2EFEB;

    //how much bigger the outline cube is, sets the border thickness
    private static final float OUTLINE_SCALE = 1.35F;

    //where each charge floats, degrees around the limbs' arc center
    private static final float[] CUBE_ANGLES = {130, 155, 205, 230};

    private static final float SCALE = 1.25F;

    private RequiemModel model;

    public RequiemItemRenderer()
    {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay)
    {
        //baked lazily, entity models aren't loaded when the renderer is created
        if (model == null)
            model = new RequiemModel(Minecraft.getInstance().getEntityModels().bakeLayer(RequiemModel.LAYER_LOCATION));

        Minecraft mc = Minecraft.getInstance();
        double time = mc.level == null ? 0 : mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(true);

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);

        //laid diagonally with the tip to the top left like a vanilla bow sprite, so the bow display transforms hold it the same way
        //gui, ground and fixed undo the tilt in the item model
        poseStack.mulPose(Axis.ZP.rotationDegrees(-45));
        poseStack.scale(SCALE, SCALE, SCALE);

        var solid = buffer.getBuffer(RenderType.entityCutout(RequiemModel.TEXTURE));
        model.frame.render(poseStack, solid, packedLight, packedOverlay, FRAME_COLOR);
        model.limbs.render(poseStack, solid, packedLight, packedOverlay, LIMB_COLOR);
        model.bolt.render(poseStack, solid, packedLight, packedOverlay, BOLT_COLOR);

        //one spinning cube per charge, full bright and opaque
        //the refilling one grows and fades in with the charge, so it's fully opaque right as it becomes a charge
        int charges = QueensRequiemItem.getCharges(stack);
        float progress = QueensRequiemItem.getRechargeProgress(stack, time);

        for (int i = 0; i < CUBE_ANGLES.length; i++)
        {
            float scale;
            int color;

            if (i < charges)
            {
                scale = 1;
                color = CUBE_COLOR;
            }
            else if (i == charges && progress > 0)
            {
                scale = progress;
                color = FastColor.ARGB32.color(Math.round(progress * 255), CUBE_COLOR);
            }
            else continue;

            double angle = Math.toRadians(CUBE_ANGLES[i]);
            float bob = (float) Math.sin(time * 0.1 + i) * 0.4F;

            poseStack.pushPose();
            poseStack.translate(
                    (RequiemModel.ARC_X + RequiemModel.CUBE_RADIUS * Math.cos(angle)) / 16.0F,
                    (RequiemModel.CUBE_RADIUS * Math.sin(angle) + bob) / 16.0F,
                    0);
            poseStack.mulPose(Axis.YP.rotationDegrees((float) ((time * 4.0) % 360.0) + i * 90.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(45));
            poseStack.scale(scale, scale, scale);
            //fetched right before drawing, getting another buffer can end the previous one
            RenderType renderType = i < charges ? RenderType.entityCutout(RequiemModel.TEXTURE) : RenderType.entityTranslucent(RequiemModel.TEXTURE);
            model.cube.render(poseStack, buffer.getBuffer(renderType), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);

            //glowing border on ready charges, a bigger inside out cube so only its back faces draw
            //the cube itself hides the middle, leaving just the rim around it
            if (i < charges)
            {
                poseStack.scale(-OUTLINE_SCALE, OUTLINE_SCALE, OUTLINE_SCALE);
                //flipped normals so the back faces are lit like front faces
                poseStack.last().normal().scale(-1);
                model.cube.render(poseStack, buffer.getBuffer(RenderType.entityCutout(RequiemModel.TEXTURE)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, OUTLINE_COLOR);
            }

            poseStack.popPose();
        }

        poseStack.popPose();
    }
}
