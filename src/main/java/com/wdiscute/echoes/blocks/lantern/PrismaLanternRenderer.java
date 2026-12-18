package com.wdiscute.echoes.blocks.lantern;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.blocks.pane.PrismaPaneRenderer;
import com.wdiscute.echoes.compat.IrisCompat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.LanternBlock;
import net.neoforged.fml.ModList;

public class PrismaLanternRenderer implements BlockEntityRenderer<PrismaLanternBlockEntity>
{
    public PrismaLanternRenderer(BlockEntityRendererProvider.Context context)
    {
    }

    private static void submitBox(float grow, RenderType renderType, PoseStack poseStack, MultiBufferSource buffers, BlockPos pos,
                                  float bottom, int color1, int color2, float uBase, float vBase, int light)
    {
        VertexConsumer buffer = buffers.getBuffer(renderType);
        PoseStack.Pose pose = poseStack.last();

        float min = 5.5F / 16 - grow;
        float max = 10.5F / 16 + grow;
        float top = bottom + 5.0F / 16;

        //south
        addVertex(pose, buffer, pos, min, bottom, max, min, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, max, bottom, max, max, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, max, top, max, max, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, min, top, max, min, color1, color2, uBase, vBase, light);

        //north
        addVertex(pose, buffer, pos, max, bottom, min, 1 - max, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, min, bottom, min, 1 - min, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, min, top, min, 1 - min, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, max, top, min, 1 - max, color1, color2, uBase, vBase, light);

        //east
        addVertex(pose, buffer, pos, max, bottom, max, 1 - max, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, max, bottom, min, 1 - min, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, max, top, min, 1 - min, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, max, top, max, 1 - max, color1, color2, uBase, vBase, light);

        //west
        addVertex(pose, buffer, pos, min, bottom, min, min, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, min, bottom, max, max, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, min, top, max, max, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, min, top, min, min, color1, color2, uBase, vBase, light);
    }

    private static void addVertex(PoseStack.Pose pose, VertexConsumer buffer, BlockPos pos, float x, float y, float z, float textureX,
                                  int color1, int color2, float uBase, float vBase, int light)
    {
        int[] color = PrismaPaneRenderer.getVertexColor(pos.getX() + x, pos.getY() + y, pos.getZ() + z, color1, color2);

        float u = uBase + textureX * PrismaPaneRenderer.CROP_SCALE;
        float v = vBase + y * PrismaPaneRenderer.CROP_SCALE;

        buffer.addVertex(pose, x, y, z)
                .setColor(color[0], color[1], color[2], 255)
                .setUv(u, v)
                .setUv1(0, 10)
                .setUv2(light, 0)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public void render(PrismaLanternBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay)
    {
        BlockPos pos = be.getBlockPos();

        //glass is 1 pixel higher when hanging
        float bottom = 1.0F / 16;
        if (be.getBlockState().getValue(LanternBlock.HANGING))
            bottom = 2.0F / 16;

        int color1 = 0xFFbeb0eb;
        int color2 = 0xFF5d8fd4;

        int color21 = 0xFFdecced;
        int color22 = 0xFFd9c0ed;

        float uBase = PrismaPaneRenderer.cellOffset(pos.getX() + pos.getZ());
        float vBase = PrismaPaneRenderer.cellOffset(pos.getY());

        //lower light and unbatched with iris shaders
        int light = packedLight;
        MultiBufferSource buffers = PrismaPaneRenderer.PANE_BUFFERS;
        if (ModList.get().isLoaded("iris") && IrisCompat.isShaderPackInUse())
        {
            light = 0xF000D8;
            buffers = bufferSource;
        }

        //base
        submitBox(0, PrismaPaneRenderer.BASE, poseStack, buffers, pos, bottom, color1, color2, uBase, vBase, light);

        //drifting layers
        submitBox(0.002F, PrismaPaneRenderer.LAYER_1, poseStack, buffers, pos, bottom, color21, color22,
                uBase + PrismaPaneRenderer.drift(86000F, 1F), vBase + PrismaPaneRenderer.drift(30000F, -1F), light);

        submitBox(0.004F, PrismaPaneRenderer.LAYER_2, poseStack, buffers, pos, bottom, color21, color22,
                uBase + PrismaPaneRenderer.drift(53000F, 1F), vBase + PrismaPaneRenderer.drift(44000F, 1F), light);

        submitBox(0.004F, PrismaPaneRenderer.LAYER_3, poseStack, buffers, pos, bottom, color21, color22,
                uBase + PrismaPaneRenderer.drift(93000F, 1F), vBase + PrismaPaneRenderer.drift(94000F, -1F), light);

        submitBox(0.004F, PrismaPaneRenderer.LAYER_4, poseStack, buffers, pos, bottom, color21, color22,
                uBase + PrismaPaneRenderer.drift(113000F, -1F), vBase + PrismaPaneRenderer.drift(114000F, -1F), light);
    }
}
