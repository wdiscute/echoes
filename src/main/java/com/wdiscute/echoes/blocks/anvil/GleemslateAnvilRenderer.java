package com.wdiscute.echoes.blocks.anvil;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class GleemslateAnvilRenderer implements BlockEntityRenderer<GleemslateAnvilBlockEntity>
{
    private final ItemRenderer itemRenderer;

    public GleemslateAnvilRenderer(BlockEntityRendererProvider.Context context)
    {
        itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(GleemslateAnvilBlockEntity forge, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay)
    {
        int count = forge.onAnvil.size();
        if (count == 0 && forge.revealed.isEmpty()) return;

        Direction facing = forge.getBlockState().getValue(GleemslateAnvilBlock.FACING);

        poseStack.pushPose();
        poseStack.translate(0.5, 1.01, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        //finished item lying flat in the middle
        if (!forge.revealed.isEmpty())
        {
            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees(90));
            poseStack.scale(0.6f, 0.6f, 0.6f);
            itemRenderer.renderStatic(forge.revealed, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, bufferSource, forge.getLevel(), 0);
            poseStack.popPose();
        }

        //materials in a row, closing in each strike
        float spacing = 0.25f * (3 - forge.strikes) / 3;
        for (int i = 0; i < count; i++)
        {
            ItemStack stack = forge.onAnvil.get(i);

            poseStack.pushPose();
            poseStack.translate((i - (count - 1) / 2f) * spacing, i * 0.001, 0);
            poseStack.mulPose(Axis.XP.rotationDegrees(90));
            poseStack.scale(0.35f, 0.35f, 0.35f);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, bufferSource, forge.getLevel(), i);
            poseStack.popPose();
        }

        poseStack.popPose();
    }
}
