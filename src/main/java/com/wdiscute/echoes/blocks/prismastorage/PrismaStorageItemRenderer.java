package com.wdiscute.echoes.blocks.prismastorage;

import com.mojang.blaze3d.vertex.PoseStack;
import com.wdiscute.echoes.registry.ECBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class PrismaStorageItemRenderer extends BlockEntityWithoutLevelRenderer
{
    private PrismaStorageBlockEntity chest;

    public PrismaStorageItemRenderer()
    {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay)
    {
        //created on first render
        if (chest == null)
            chest = new PrismaStorageBlockEntity(BlockPos.ZERO, ECBlocks.PRISMA_STORAGE.get().defaultBlockState());

        Minecraft.getInstance().getBlockEntityRenderDispatcher().renderItem(chest, poseStack, buffer, packedLight, packedOverlay);
    }
}
