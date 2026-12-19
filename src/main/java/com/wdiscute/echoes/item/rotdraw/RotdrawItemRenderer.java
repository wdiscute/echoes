package com.wdiscute.echoes.item.rotdraw;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.wdiscute.echoes.item.RotdrawItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class RotdrawItemRenderer extends BlockEntityWithoutLevelRenderer
{
    public RotdrawItemRenderer()
    {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay)
    {
        Minecraft mc = Minecraft.getInstance();
        float time = 0;
        if (mc.level != null)
            time = mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(true);

        //limbs
        RotdrawModel.render(RotdrawModel.LIMBS, poseStack, buffer.getBuffer(RenderType.entityCutout(RotdrawModel.TEXTURE)), packedLight, packedOverlay, -1);

        //grip wraps the arm, hidden in first person
        if (!displayContext.firstPerson())
            RotdrawModel.render(RotdrawModel.GRIP, poseStack, buffer.getBuffer(RenderType.entityCutout(RotdrawModel.TEXTURE)), packedLight, packedOverlay, -1);

        float charge = RotdrawItem.getSouls(stack) / RotdrawItem.MAX_SOULS;
        if (charge <= 0) return;

        //blob swells at the nock for the first half, then stretches into the bolt
        float swell = Math.min(1, charge * 2);
        float stretch = Math.max(0, charge * 2 - 1);
        float length = Mth.lerp(stretch, 0.3F, 1) * swell;
        float thickness = Mth.lerp(stretch, 0.8F, 1) * swell;

        poseStack.pushPose();
        poseStack.translate(6.5F / 16, 0, 7F / 16);
        poseStack.scale(length, thickness, thickness);

        //spins around its length when full
        if (charge >= 1)
            poseStack.mulPose(Axis.XP.rotationDegrees(time * 8));

        poseStack.translate(-6.5F / 16, 0, -7F / 16);

        if (charge >= 1)
        {
            //full bright glow
            RotdrawModel.render(RotdrawModel.BOLT, poseStack, buffer.getBuffer(RenderType.entityCutout(RotdrawModel.TEXTURE)), LightTexture.FULL_BRIGHT, packedOverlay, -1);
        }
        else
        {
            //dark and see through while forming, denser as it fills
            int color = FastColor.ARGB32.lerp(charge, 0xFF0A2E33, 0xFFFFFFFF);
            color = FastColor.ARGB32.color(Math.round(Mth.lerp(charge, 0.35F, 1) * 255), color);
            RotdrawModel.render(RotdrawModel.BOLT, poseStack, buffer.getBuffer(RenderType.entityTranslucent(RotdrawModel.TEXTURE)), packedLight, packedOverlay, color);
        }

        poseStack.popPose();
    }
}
