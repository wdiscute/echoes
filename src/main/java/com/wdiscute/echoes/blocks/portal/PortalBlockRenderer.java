package com.wdiscute.echoes.blocks.portal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.wdiscute.echoes.entity.misc.portal.TimelessPortalRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

public class PortalBlockRenderer implements BlockEntityRenderer<PortalBlockEntity>
{
    public PortalBlockRenderer(BlockEntityRendererProvider.Context context)
    {
    }

    @Override
    public void render(PortalBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay)
    {
        if (!be.regenerating) return;
        if (!be.getBlockState().getValue(PortalBlock.STATE).equals(PortalBlock.State.CLOSED)) return;

        //dotted portal, more dots the closer it is to reopening
        float yaw = be.getBlockState().getValue(PortalBlock.FACING).toYRot();
        TimelessPortalRenderer.renderRegenerating(be.getBlockPos(), yaw, be.getRegenProgress(partialTick), partialTick, poseStack, bufferSource);
    }

    @Override
    public AABB getRenderBoundingBox(PortalBlockEntity be)
    {
        return new AABB(be.getBlockPos()).inflate(6);
    }
}
