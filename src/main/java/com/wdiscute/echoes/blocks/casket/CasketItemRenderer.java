package com.wdiscute.echoes.blocks.casket;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class CasketItemRenderer extends BlockEntityWithoutLevelRenderer
{
    private CasketModel model;

    public CasketItemRenderer()
    {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay)
    {
        //baked lazily, entity models aren't loaded when the renderer is created
        if (model == null)
            model = new CasketModel(Minecraft.getInstance().getEntityModels().bakeLayer(CasketModel.LAYER_LOCATION));

        CasketRenderer.render(model, 0, 0.5F, CasketRenderer.FLOAT_HEIGHT, 0, 0, 0, poseStack, buffer, packedLight, packedOverlay);
    }
}
