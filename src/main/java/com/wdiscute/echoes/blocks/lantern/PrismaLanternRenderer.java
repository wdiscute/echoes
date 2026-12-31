package com.wdiscute.echoes.blocks.lantern;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.Echoes;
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
                                  float bottom, int color1, int color2, float uBase, float vBase, int light, int alpha)
    {
        VertexConsumer buffer = buffers.getBuffer(renderType);
        PoseStack.Pose pose = poseStack.last();

        float min = 5.5F / 16 - grow;
        float max = 10.5F / 16 + grow;
        float top = bottom + 5.0F / 16;

        //south
        addVertex(pose, buffer, pos, min, bottom, max, min, color1, color2, uBase, vBase, light, alpha);
        addVertex(pose, buffer, pos, max, bottom, max, max, color1, color2, uBase, vBase, light, alpha);
        addVertex(pose, buffer, pos, max, top, max, max, color1, color2, uBase, vBase, light, alpha);
        addVertex(pose, buffer, pos, min, top, max, min, color1, color2, uBase, vBase, light, alpha);

        //north
        addVertex(pose, buffer, pos, max, bottom, min, 1 - max, color1, color2, uBase, vBase, light, alpha);
        addVertex(pose, buffer, pos, min, bottom, min, 1 - min, color1, color2, uBase, vBase, light, alpha);
        addVertex(pose, buffer, pos, min, top, min, 1 - min, color1, color2, uBase, vBase, light, alpha);
        addVertex(pose, buffer, pos, max, top, min, 1 - max, color1, color2, uBase, vBase, light, alpha);

        //east
        addVertex(pose, buffer, pos, max, bottom, max, 1 - max, color1, color2, uBase, vBase, light, alpha);
        addVertex(pose, buffer, pos, max, bottom, min, 1 - min, color1, color2, uBase, vBase, light, alpha);
        addVertex(pose, buffer, pos, max, top, min, 1 - min, color1, color2, uBase, vBase, light, alpha);
        addVertex(pose, buffer, pos, max, top, max, 1 - max, color1, color2, uBase, vBase, light, alpha);

        //west
        addVertex(pose, buffer, pos, min, bottom, min, min, color1, color2, uBase, vBase, light, alpha);
        addVertex(pose, buffer, pos, min, bottom, max, max, color1, color2, uBase, vBase, light, alpha);
        addVertex(pose, buffer, pos, min, top, max, max, color1, color2, uBase, vBase, light, alpha);
        addVertex(pose, buffer, pos, min, top, min, min, color1, color2, uBase, vBase, light, alpha);
    }

    private static void addVertex(PoseStack.Pose pose, VertexConsumer buffer, BlockPos pos, float x, float y, float z, float textureX,
                                  int color1, int color2, float uBase, float vBase, int light, int alpha)
    {
        int[] color = PrismaPaneRenderer.getVertexColor(pos.getX() + x, pos.getY() + y, pos.getZ() + z, color1, color2);

        float u = uBase + textureX * PrismaPaneRenderer.CROP_SCALE;
        float v = vBase + y * PrismaPaneRenderer.CROP_SCALE;

        buffer.addVertex(pose, x, y, z)
                .setColor(color[0], color[1], color[2], alpha)
                .setUv(u, v)
                .setUv1(0, 10)
                .setUv2(light, 0)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public void render(PrismaLanternBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay)
    {
        renderGlass(be.getBlockPos(), be.getBlockState().getValue(LanternBlock.HANGING), poseStack, bufferSource, packedLight,
                0xFFbeb0eb, 0xFF5d8fd4, 0xFFdecced, 0xFFd9c0ed, 255);
    }

    //color1 and color2 for the base, color21 and color22 for the drifting layers
    public static void renderGlass(BlockPos pos, boolean hanging, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                                   int color1, int color2, int color21, int color22, int alpha)
    {
        //glass is 1 pixel higher when hanging
        float bottom = 1.0F / 16;
        if (hanging)
            bottom = 2.0F / 16;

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

        //see-through and unbatched while fading in
        RenderType base = PrismaPaneRenderer.BASE;
        RenderType layer1 = PrismaPaneRenderer.LAYER_1;
        if (alpha < 255)
        {
            base = RenderType.entityTranslucent(Echoes.rl("textures/pane_base.png"));
            layer1 = RenderType.entityTranslucent(Echoes.rl("textures/pane_layer_1.png"));
            buffers = bufferSource;
        }

        //base
        submitBox(0, base, poseStack, buffers, pos, bottom, color1, color2, uBase, vBase, light, alpha);

        if (!PrismaPaneRenderer.shouldRenderLayers(pos)) return;

        //drifting layers
        submitBox(0.002F, layer1, poseStack, buffers, pos, bottom, color21, color22,
                uBase + PrismaPaneRenderer.drift(86000F, 1F), vBase + PrismaPaneRenderer.drift(30000F, -1F), light, alpha);

        submitBox(0.004F, PrismaPaneRenderer.LAYER_2, poseStack, buffers, pos, bottom, color21, color22,
                uBase + PrismaPaneRenderer.drift(53000F, 1F), vBase + PrismaPaneRenderer.drift(44000F, 1F), light, alpha);

        submitBox(0.004F, PrismaPaneRenderer.LAYER_3, poseStack, buffers, pos, bottom, color21, color22,
                uBase + PrismaPaneRenderer.drift(93000F, 1F), vBase + PrismaPaneRenderer.drift(94000F, -1F), light, alpha);

        submitBox(0.004F, PrismaPaneRenderer.LAYER_4, poseStack, buffers, pos, bottom, color21, color22,
                uBase + PrismaPaneRenderer.drift(113000F, -1F), vBase + PrismaPaneRenderer.drift(114000F, -1F), light, alpha);
    }
}
