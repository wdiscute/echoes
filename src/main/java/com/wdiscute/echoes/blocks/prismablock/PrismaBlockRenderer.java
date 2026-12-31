package com.wdiscute.echoes.blocks.prismablock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.blocks.pane.PrismaPaneRenderer;
import com.wdiscute.echoes.compat.IrisCompat;
import com.wdiscute.echoes.registry.ECBlocks;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class PrismaBlockRenderer implements BlockEntityRenderer<PrismaBlockEntity>
{
    public PrismaBlockRenderer(BlockEntityRendererProvider.Context context)
    {
    }

    private static void submitFace(Direction face, float offset, RenderType renderType, PoseStack poseStack, MultiBufferSource buffers,
                                   BlockPos pos, int color1, int color2, float uDrift, float vDrift, int light)
    {
        VertexConsumer buffer = buffers.getBuffer(renderType);
        PoseStack.Pose pose = poseStack.last();

        float min = -offset;
        float max = 1 + offset;

        //edges of the face
        float start = Math.max(0, min);
        float end = Math.min(1, max);

        switch (face)
        {
            case SOUTH ->
            {
                addVertex(pose, buffer, pos, face, start, start, max, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, end, start, max, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, end, end, max, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, start, end, max, color1, color2, uDrift, vDrift, light);
            }

            case NORTH ->
            {
                addVertex(pose, buffer, pos, face, end, start, min, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, start, start, min, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, start, end, min, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, end, end, min, color1, color2, uDrift, vDrift, light);
            }

            case EAST ->
            {
                addVertex(pose, buffer, pos, face, max, start, end, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, max, start, start, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, max, end, start, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, max, end, end, color1, color2, uDrift, vDrift, light);
            }

            case WEST ->
            {
                addVertex(pose, buffer, pos, face, min, start, start, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, min, start, end, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, min, end, end, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, min, end, start, color1, color2, uDrift, vDrift, light);
            }

            case UP ->
            {
                addVertex(pose, buffer, pos, face, start, max, end, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, end, max, end, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, end, max, start, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, start, max, start, color1, color2, uDrift, vDrift, light);
            }

            case DOWN ->
            {
                addVertex(pose, buffer, pos, face, start, min, start, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, end, min, start, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, end, min, end, color1, color2, uDrift, vDrift, light);
                addVertex(pose, buffer, pos, face, start, min, end, color1, color2, uDrift, vDrift, light);
            }
        }
    }

    private static void addVertex(PoseStack.Pose pose, VertexConsumer buffer, BlockPos pos, Direction face, float x, float y, float z,
                                  int color1, int color2, float uDrift, float vDrift, int light)
    {
        int[] color = PrismaPaneRenderer.getVertexColor(pos.getX() + x, pos.getY() + y, pos.getZ() + z, color1, color2);

        //north and south
        float u = PrismaPaneRenderer.cellOffset(pos.getX()) + x * PrismaPaneRenderer.CROP_SCALE;
        float v = PrismaPaneRenderer.cellOffset(pos.getY()) + y * PrismaPaneRenderer.CROP_SCALE;

        //east and west
        if (face.getAxis() == Direction.Axis.X)
            u = PrismaPaneRenderer.cellOffset(pos.getZ()) + z * PrismaPaneRenderer.CROP_SCALE;

        //top and bottom
        if (face.getAxis() == Direction.Axis.Y)
            v = PrismaPaneRenderer.cellOffset(pos.getZ()) + z * PrismaPaneRenderer.CROP_SCALE;

        buffer.addVertex(pose, x, y, z)
                .setColor(color[0], color[1], color[2], 255)
                .setUv(u + uDrift, v + vDrift)
                .setUv1(0, 10)
                .setUv2(light, 0)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    //if the camera is in front of the face
    private static boolean isFacingCamera(Direction face, Vector3f camera)
    {
        return switch (face)
        {
            case SOUTH -> camera.z > 1;
            case NORTH -> camera.z < 0;
            case EAST -> camera.x > 1;
            case WEST -> camera.x < 0;
            case UP -> camera.y > 1;
            case DOWN -> camera.y < 0;
        };
    }

    @Override
    public boolean shouldRender(PrismaBlockEntity blockEntity, Vec3 cameraPosition)
    {
        return true;
    }

    @Override
    public void render(PrismaBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay)
    {
        BlockPos pos = be.getBlockPos();
        BlockState bs = be.getBlockState();

        //lamp prisma is half a pixel inside the frame
        float offset = 0;
        if (bs.is(ECBlocks.PRISMA_LAMP))
            offset = -0.5F / 16;

        int color1 = 0xFFbeb0eb;
        int color2 = 0xFF5d8fd4;

        int color21 = 0xFFdecced;
        int color22 = 0xFFd9c0ed;

        //lower light and unbatched with iris shaders
        boolean shaders = ModList.get().isLoaded("iris") && IrisCompat.isShaderPackInUse();
        int light = packedLight;
        MultiBufferSource buffers = PrismaPaneRenderer.PANE_BUFFERS;
        if (shaders)
        {
            light = 0xF000D8;
            buffers = bufferSource;
        }

        Vector3f camera = new Matrix4f(poseStack.last().pose()).invert().transformPosition(new Vector3f());

        boolean layers = PrismaPaneRenderer.shouldRenderLayers(pos);

        for (Direction face : Direction.values())
        {
            //all sides cast shadows with shaders
            if (!shaders && !isFacingCamera(face, camera)) continue;

            //covered by the next block
            if (!Block.shouldRenderFace(bs, be.getLevel(), pos, face, pos.relative(face))) continue;

            //base
            submitFace(face, offset, PrismaPaneRenderer.BASE, poseStack, buffers, pos, color1, color2,
                    0, 0, light);

            if (!layers) continue;

            //drifting layers
            submitFace(face, offset + 0.002F, PrismaPaneRenderer.LAYER_1, poseStack, buffers, pos, color21, color22,
                    PrismaPaneRenderer.drift(86000F, 1F), PrismaPaneRenderer.drift(30000F, -1F), light);

            submitFace(face, offset + 0.004F, PrismaPaneRenderer.LAYER_2, poseStack, buffers, pos, color21, color22,
                    PrismaPaneRenderer.drift(53000F, 1F), PrismaPaneRenderer.drift(44000F, 1F), light);

            submitFace(face, offset + 0.004F, PrismaPaneRenderer.LAYER_3, poseStack, buffers, pos, color21, color22,
                    PrismaPaneRenderer.drift(93000F, 1F), PrismaPaneRenderer.drift(94000F, -1F), light);

            submitFace(face, offset + 0.004F, PrismaPaneRenderer.LAYER_4, poseStack, buffers, pos, color21, color22,
                    PrismaPaneRenderer.drift(113000F, -1F), PrismaPaneRenderer.drift(114000F, -1F), light);
        }
    }
}
