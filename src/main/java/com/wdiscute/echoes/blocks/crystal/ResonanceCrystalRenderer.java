package com.wdiscute.echoes.blocks.crystal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.blocks.pane.PrismaPaneRenderer;
import com.wdiscute.echoes.compat.IrisCompat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.fml.ModList;

public class ResonanceCrystalRenderer implements BlockEntityRenderer<ResonanceCrystalBlockEntity>
{
    public ResonanceCrystalRenderer(BlockEntityRendererProvider.Context context)
    {
    }

    private static void submitCrystal(float grow, RenderType renderType, PoseStack poseStack, MultiBufferSource buffers, BlockPos pos,
                                      float spin, float centerY, int color1, int color2, float uBase, float vBase, int light)
    {
        VertexConsumer buffer = buffers.getBuffer(renderType);
        PoseStack.Pose pose = poseStack.last();

        float radius = 0.22F + grow;
        float height = 0.34F + grow;

        //octahedron, 4 faces on top and 4 below
        for (int i = 0; i < 4; i++)
        {
            float angle1 = spin + i * Mth.HALF_PI;
            float angle2 = angle1 + Mth.HALF_PI;

            float x1 = 0.5F + Mth.cos(angle1) * radius;
            float z1 = 0.5F + Mth.sin(angle1) * radius;
            float x2 = 0.5F + Mth.cos(angle2) * radius;
            float z2 = 0.5F + Mth.sin(angle2) * radius;

            //upper face
            addVertex(pose, buffer, pos, 0.5F, centerY + height, 0.5F, 0.5F, 1, color1, color2, uBase, vBase, light);
            addVertex(pose, buffer, pos, x2, centerY, z2, 1, 0, color1, color2, uBase, vBase, light);
            addVertex(pose, buffer, pos, x1, centerY, z1, 0, 0, color1, color2, uBase, vBase, light);
            addVertex(pose, buffer, pos, x1, centerY, z1, 0, 0, color1, color2, uBase, vBase, light);

            //lower face
            addVertex(pose, buffer, pos, 0.5F, centerY - height, 0.5F, 0.5F, 1, color1, color2, uBase, vBase, light);
            addVertex(pose, buffer, pos, x1, centerY, z1, 0, 0, color1, color2, uBase, vBase, light);
            addVertex(pose, buffer, pos, x2, centerY, z2, 1, 0, color1, color2, uBase, vBase, light);
            addVertex(pose, buffer, pos, x2, centerY, z2, 1, 0, color1, color2, uBase, vBase, light);
        }
    }

    private static void submitStand(float grow, RenderType renderType, PoseStack poseStack, MultiBufferSource buffers, BlockPos pos,
                                    int color1, int color2, float uBase, float vBase, int light)
    {
        VertexConsumer buffer = buffers.getBuffer(renderType);
        PoseStack.Pose pose = poseStack.last();

        //6x6 pixels, 2 pixels tall
        float min = 5.0F / 16 - grow;
        float max = 11.0F / 16 + grow;
        float bottom = 0;
        float top = 2.0F / 16 + grow;

        //top
        addVertex(pose, buffer, pos, min, top, max, min, max, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, max, top, max, max, max, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, max, top, min, max, min, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, min, top, min, min, min, color1, color2, uBase, vBase, light);

        //south
        addVertex(pose, buffer, pos, min, bottom, max, min, bottom, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, max, bottom, max, max, bottom, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, max, top, max, max, top, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, min, top, max, min, top, color1, color2, uBase, vBase, light);

        //north
        addVertex(pose, buffer, pos, max, bottom, min, max, bottom, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, min, bottom, min, min, bottom, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, min, top, min, min, top, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, max, top, min, max, top, color1, color2, uBase, vBase, light);

        //east
        addVertex(pose, buffer, pos, max, bottom, max, max, bottom, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, max, bottom, min, min, bottom, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, max, top, min, min, top, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, max, top, max, max, top, color1, color2, uBase, vBase, light);

        //west
        addVertex(pose, buffer, pos, min, bottom, min, min, bottom, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, min, bottom, max, max, bottom, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, min, top, max, max, top, color1, color2, uBase, vBase, light);
        addVertex(pose, buffer, pos, min, top, min, min, top, color1, color2, uBase, vBase, light);
    }

    private static void addVertex(PoseStack.Pose pose, VertexConsumer buffer, BlockPos pos, float x, float y, float z, float textureX, float textureY,
                                  int color1, int color2, float uBase, float vBase, int light)
    {
        int[] color = PrismaPaneRenderer.getVertexColor(pos.getX() + x, pos.getY() + y, pos.getZ() + z, color1, color2);

        float u = uBase + textureX * PrismaPaneRenderer.CROP_SCALE;
        float v = vBase + textureY * PrismaPaneRenderer.CROP_SCALE;

        buffer.addVertex(pose, x, y, z)
                .setColor(color[0], color[1], color[2], 255)
                .setUv(u, v)
                .setUv1(0, 10)
                .setUv2(light, 0)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public void render(ResonanceCrystalBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay)
    {
        BlockPos pos = be.getBlockPos();
        float time = be.getLevel().getGameTime() + partialTick;

        //how lit it is, drains as the timer runs out
        float lit = 0;
        if (be.solved)
            lit = 1;
        else if (be.isLit())
            lit = Mth.clamp((be.litUntil - time) / be.duration, 0, 1);

        //dim when dark, bright prisma when lit
        int color1 = FastColor.ARGB32.lerp(lit, 0xFF4A4570, 0xFFF0E8FF);
        int color2 = FastColor.ARGB32.lerp(lit, 0xFF2A3F66, 0xFF8FB2F0);

        int color21 = FastColor.ARGB32.lerp(lit, 0xFF6A6080, 0xFFDECCED);
        int color22 = FastColor.ARGB32.lerp(lit, 0xFF5A5078, 0xFFD9C0ED);

        float spin = time * 0.03F;
        float centerY = 0.56F + Mth.sin(time * 0.08F) * 0.04F;

        //swells a little while lit
        float swell = lit * 0.03F;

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

        boolean layers = PrismaPaneRenderer.shouldRenderLayers(pos);

        //base
        submitCrystal(swell, PrismaPaneRenderer.BASE, poseStack, buffers, pos, spin, centerY, color1, color2, uBase, vBase, light);

        //drifting layers
        if (layers)
        {
            submitCrystal(swell + 0.002F, PrismaPaneRenderer.LAYER_1, poseStack, buffers, pos, spin, centerY, color21, color22,
                    uBase + PrismaPaneRenderer.drift(86000F, 1F), vBase + PrismaPaneRenderer.drift(30000F, -1F), light);

            submitCrystal(swell + 0.004F, PrismaPaneRenderer.LAYER_2, poseStack, buffers, pos, spin, centerY, color21, color22,
                    uBase + PrismaPaneRenderer.drift(53000F, 1F), vBase + PrismaPaneRenderer.drift(44000F, 1F), light);

            submitCrystal(swell + 0.004F, PrismaPaneRenderer.LAYER_3, poseStack, buffers, pos, spin, centerY, color21, color22,
                    uBase + PrismaPaneRenderer.drift(93000F, 1F), vBase + PrismaPaneRenderer.drift(94000F, -1F), light);

            submitCrystal(swell + 0.004F, PrismaPaneRenderer.LAYER_4, poseStack, buffers, pos, spin, centerY, color21, color22,
                    uBase + PrismaPaneRenderer.drift(113000F, -1F), vBase + PrismaPaneRenderer.drift(114000F, -1F), light);
        }

        //stand, only with a block under
        if (be.getLevel().getBlockState(pos.below()).isAir()) return;

        submitStand(0, PrismaPaneRenderer.BASE, poseStack, buffers, pos, 0xFFbeb0eb, 0xFF5d8fd4, uBase, vBase, light);

        if (!layers) return;

        submitStand(0.002F, PrismaPaneRenderer.LAYER_1, poseStack, buffers, pos, 0xFFdecced, 0xFFd9c0ed,
                uBase + PrismaPaneRenderer.drift(86000F, 1F), vBase + PrismaPaneRenderer.drift(30000F, -1F), light);

        submitStand(0.004F, PrismaPaneRenderer.LAYER_2, poseStack, buffers, pos, 0xFFdecced, 0xFFd9c0ed,
                uBase + PrismaPaneRenderer.drift(53000F, 1F), vBase + PrismaPaneRenderer.drift(44000F, 1F), light);

        submitStand(0.004F, PrismaPaneRenderer.LAYER_3, poseStack, buffers, pos, 0xFFdecced, 0xFFd9c0ed,
                uBase + PrismaPaneRenderer.drift(93000F, 1F), vBase + PrismaPaneRenderer.drift(94000F, -1F), light);

        submitStand(0.004F, PrismaPaneRenderer.LAYER_4, poseStack, buffers, pos, 0xFFdecced, 0xFFd9c0ed,
                uBase + PrismaPaneRenderer.drift(113000F, -1F), vBase + PrismaPaneRenderer.drift(114000F, -1F), light);
    }
}
