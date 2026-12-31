package com.wdiscute.echoes.blocks.pane;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.blocks.PrismaPaneBlock;
import com.wdiscute.echoes.compat.IrisCompat;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.LinkedHashMap;
import java.util.SequencedMap;

public class PrismaPaneRenderer implements BlockEntityRenderer<PrismaPaneBlockEntity>
{
    public PrismaPaneRenderer(BlockEntityRendererProvider.Context context)
    {
    }

    public static final RenderType BASE = RenderType.entityCutout(Echoes.rl("textures/pane_base.png"));
    public static final RenderType LAYER_1 = RenderType.entityCutout(Echoes.rl("textures/pane_layer_1.png"));
    public static final RenderType LAYER_2 = RenderType.entityTranslucent(Echoes.rl("textures/pane_layer_2.png"));
    public static final RenderType LAYER_3 = RenderType.entityTranslucent(Echoes.rl("textures/pane_layer_3.png"));
    public static final RenderType LAYER_4 = RenderType.entityTranslucent(Echoes.rl("textures/pane_layer_4.png"));

    //every pane writes into this, then it gets drawn once per frame in flush() so all panes are 5 draw calls total
    public static final MultiBufferSource.BufferSource PANE_BUFFERS = createBuffers();

    private static MultiBufferSource.BufferSource createBuffers()
    {
        SequencedMap<RenderType, ByteBufferBuilder> buffers = new LinkedHashMap<>();
        buffers.put(BASE, new ByteBufferBuilder(BASE.bufferSize()));
        buffers.put(LAYER_1, new ByteBufferBuilder(LAYER_1.bufferSize()));
        buffers.put(LAYER_2, new ByteBufferBuilder(LAYER_2.bufferSize()));
        buffers.put(LAYER_3, new ByteBufferBuilder(LAYER_3.bufferSize()));
        buffers.put(LAYER_4, new ByteBufferBuilder(LAYER_4.bufferSize()));
        return MultiBufferSource.immediateWithBuffers(buffers, new ByteBufferBuilder(256));
    }

    public static void flush()
    {
        PANE_BUFFERS.endBatch();
    }

    private static float[] rotateAroundBlockCenter(float x, float z, PrismaPaneBlock.Facing facing)
    {
        float centerX = x - 0.5F;
        float centerZ = z - 0.5F;

        float rotationX, rotationZ;
        switch (facing)
        {
            case SOUTH ->
            {
                rotationX = -centerX;
                rotationZ = -centerZ;
            }  // 180°

            case WEST ->
            {
                rotationX = centerZ;
                rotationZ = -centerX;
            }  // 90°

            case EAST ->
            {
                rotationX = -centerZ;
                rotationZ = centerX;
            }  // -90°

            default ->
            {
                rotationX = centerX;
                rotationZ = centerZ;
            }  // NORTH, 0°
        }

        return new float[]{rotationX + 0.5F, rotationZ + 0.5F};
    }

    public static int[] getVertexColor(double worldX, double worldY, double worldZ, int color1, int color2)
    {
        double time = Util.getMillis() / 60000.0d;

        double value = time
                       + worldX * 0.05F
                       + worldY * 0.05F
                       + worldZ * 0.05F;

        double progress = Mth.abs(Mth.sin((float) (value * Mth.PI)));

        int r1 = (color1 >> 16) & 0xFF;
        int g1 = (color1 >> 8) & 0xFF;
        int b1 = color1 & 0xFF;

        int r2 = (color2 >> 16) & 0xFF;
        int g2 = (color2 >> 8) & 0xFF;
        int b2 = color2 & 0xFF;

        int r = (int) Mth.lerp(progress, r1, r2);
        int g = (int) Mth.lerp(progress, g1, g2);
        int b = (int) Mth.lerp(progress, b1, b2);

        return new int[]{r, g, b};
    }

    private static final float ATLAS_SIZE = 128.0F;
    private static final float CROP_SIZE = 16.0F;
    public static final float CROP_SCALE = CROP_SIZE / ATLAS_SIZE;
    private static final int ATLAS_CELLS = 8;

    public static float cellOffset(int worldCoord)
    {
        return Math.floorMod(worldCoord, ATLAS_CELLS) * CROP_SCALE;
    }

    private static float fract(float x)
    {
        return x - Mth.floor(x);
    }

    // direction: +1 or -1. speedMs: ms per full cycle.
    public static float drift(float speedMs, float direction)
    {
        if (speedMs <= 0f) return 0f;
        return direction * fract(Util.getMillis() / speedMs);
    }

    //drifting layers only render within 40 blocks
    public static boolean shouldRenderLayers(BlockPos pos)
    {
        return pos.closerToCenterThan(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), 40);
    }

    private static void submitFace(Direction face, double offset, RenderType renderType, PoseStack poseStack, MultiBufferSource bufferSource,
                                   Vec3 blockCenter, int color1, int color2,
                                   float uBase, float vBase, PrismaPaneBlock.Facing facing, int light)
    {
        double worldX = blockCenter.x - 0.5;
        double worldY = blockCenter.y - 0.5;
        double worldZ = blockCenter.z - 0.5;

        VertexConsumer buffer = bufferSource.getBuffer(renderType);
        PoseStack.Pose pose = poseStack.last();

        float front = (float) (11 / 16F + offset);
        float back = (float) (5 / 16F - offset);
        float min = (float) -offset;
        float max = (float) (1.0F + offset);

        switch (face)
        {
            case SOUTH ->
            {
                addVertex(pose, buffer, face, 0.0F, 0.0F, front, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, 1.0F, 0.0F, front, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, 1.0F, 1.0F, front, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, 0.0F, 1.0F, front, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
            }

            case NORTH ->
            {
                addVertex(pose, buffer, face, 0.0F, 0.0F, back, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, 0.0F, 1.0F, back, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, 1.0F, 1.0F, back, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, 1.0F, 0.0F, back, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
            }

            case EAST ->
            {
                addVertex(pose, buffer, face, max, 0.0F, 11 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, max, 0.0F, 5 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, max, 1.0F, 5 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, max, 1.0F, 11 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
            }

            case WEST ->
            {
                addVertex(pose, buffer, face, min, 0.0F, 5 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, min, 0.0F, 11 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, min, 1.0F, 11 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, min, 1.0F, 5 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
            }

            case UP ->
            {
                addVertex(pose, buffer, face, 0.0F, max, 11 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, 1.0F, max, 11 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, 1.0F, max, 5 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, 0.0F, max, 5 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
            }

            case DOWN ->
            {
                addVertex(pose, buffer, face, 0.0F, min, 5 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, 1.0F, min, 5 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, 1.0F, min, 11 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
                addVertex(pose, buffer, face, 0.0F, min, 11 / 16F, worldX, worldY, worldZ, color1, color2, uBase, vBase, facing, light);
            }
        }
    }

    private static void addVertex(PoseStack.Pose pose, VertexConsumer buffer, Direction face, float x, float y, float z,
                                  double worldX, double worldY, double worldZ,
                                  int color1, int color2, float uBase, float vBase, PrismaPaneBlock.Facing facing, int light)
    {
        float[] rotated = rotateAroundBlockCenter(x, z, facing);


        double vertexWorldX = worldX + rotated[0];
        double vertexWorldY = worldY + y;
        double vertexWorldZ = worldZ + rotated[1];


        int[] color = getVertexColor(vertexWorldX, vertexWorldY, vertexWorldZ, color1, color2);


        float textureX = switch (facing)
        {
            case SOUTH, WEST -> 1.0F - x;
            default -> x;
        };
        float textureY = y;

        //left and right sides
        if (face.getAxis() == Direction.Axis.X)
            textureX = z;

        //top and bottom
        if (face.getAxis() == Direction.Axis.Y)
            textureY = z;


        float u = uBase + textureX * CROP_SCALE;
        float v = vBase + textureY * CROP_SCALE;


        buffer.addVertex(pose, x, y, z)
                .setColor(color[0], color[1], color[2], 255)
                .setUv(u, v)
                .setUv1(0, 10)
                .setUv2(light, 0)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    private static boolean shouldRenderFace(Direction face, PrismaPaneBlockEntity be, PrismaPaneBlock.Facing facing, Vector3f camera, boolean shaders)
    {
        //only the front or the back
        if (face == Direction.SOUTH) return camera.z >= 0.5F;
        if (face == Direction.NORTH) return camera.z < 0.5F;

        //all sides cast shadows with shaders
        if (!shaders)
        {
            if (face == Direction.EAST && camera.x <= 1) return false;
            if (face == Direction.WEST && camera.x >= 0) return false;
            if (face == Direction.UP && camera.y <= 1) return false;
            if (face == Direction.DOWN && camera.y >= 0) return false;
        }

        //side of the block the face is on
        Rotation rotation = switch (facing)
        {
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            case EAST -> Rotation.CLOCKWISE_90;
            default -> Rotation.NONE;
        };
        Direction side = rotation.rotate(face);

        //covered by the next block
        BlockState bs = be.getBlockState();
        BlockPos pos = be.getBlockPos();
        return Block.shouldRenderFace(bs, be.getLevel(), pos, side, pos.relative(side));
    }

    @Override
    public boolean shouldRender(PrismaPaneBlockEntity blockEntity, Vec3 cameraPosition)
    {
        return true;
    }

    @Override
    public void render(PrismaPaneBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay)
    {
        poseStack.pushPose();

        poseStack.translate(0.5F, 0.0F, 0.5F);

        PrismaPaneBlock.Facing facing = be.getBlockState().getValue(PrismaPaneBlock.FACING);
        BlockPos blockPos = be.getBlockPos();

        switch (facing)
        {
            case NORTH -> poseStack.mulPose(Axis.YP.rotationDegrees(0F));
            case SOUTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180F));
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(90F));
            case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(-90F));
        }

        poseStack.translate(-0.5F, 0.0F, -0.5F);

        int color1 = 0xFFbeb0eb;
        int color2 = 0xFF5d8fd4;

        int color21 = 0xFFdecced;
        int color22 = 0xFFd9c0ed;

        int horizontalCoord = switch (facing)
        {
            case NORTH, SOUTH -> blockPos.getX();
            case WEST, EAST -> blockPos.getZ();
            default -> blockPos.getX();
        };

        final float LAYER1_V_SPEED = 30000f, LAYER1_V_DIR = -1f;
        final float LAYER1_U_SPEED = 86000f, LAYER1_U_DIR = 1f;

        final float LAYER2_V_SPEED = 44000f, LAYER2_V_DIR = 1f;
        final float LAYER2_U_SPEED = 53000f, LAYER2_U_DIR = 1f;

        final float LAYER3_V_SPEED = 94000f, LAYER3_V_DIR = -1f;
        final float LAYER3_U_SPEED = 93000f, LAYER3_U_DIR = 1f;

        final float LAYER4_V_SPEED = 114000f, LAYER4_V_DIR = -1f;
        final float LAYER4_U_SPEED = 113000f, LAYER4_U_DIR = -1f;

        float uBaseBase = cellOffset(horizontalCoord);
        float vBaseBase = cellOffset(blockPos.getY());

        float uBaseLayer1 = uBaseBase + drift(LAYER1_U_SPEED, LAYER1_U_DIR);
        float vBaseLayer1 = vBaseBase + drift(LAYER1_V_SPEED, LAYER1_V_DIR);

        float uBaseLayer2 = uBaseBase + drift(LAYER2_U_SPEED, LAYER2_U_DIR);
        float vBaseLayer2 = vBaseBase + drift(LAYER2_V_SPEED, LAYER2_V_DIR);

        float uBaseLayer3 = uBaseBase + drift(LAYER3_U_SPEED, LAYER3_U_DIR);
        float vBaseLayer3 = vBaseBase + drift(LAYER3_V_SPEED, LAYER3_V_DIR);

        float uBaseLayer4 = uBaseBase + drift(LAYER4_U_SPEED, LAYER4_U_DIR);
        float vBaseLayer4 = vBaseBase + drift(LAYER4_V_SPEED, LAYER4_V_DIR);

        //if iris, use lower light so it doesn't look as bright, otherwise use block light
        boolean shaders = ModList.get().isLoaded("iris") && IrisCompat.isShaderPackInUse();
        int light = shaders ? 0xF000D8 : packedLight;

        MultiBufferSource buffers = shaders ? bufferSource : PANE_BUFFERS;

        Vec3 center = blockPos.getCenter();

        Vector3f camera = new Matrix4f(poseStack.last().pose()).invert().transformPosition(new Vector3f());

        boolean layers = shouldRenderLayers(blockPos);

        for (Direction face : Direction.values())
        {
            if (!shouldRenderFace(face, be, facing, camera, shaders)) continue;

            submitFace(face, 0, BASE, poseStack, buffers,
                    center, color1, color2, uBaseBase, vBaseBase, facing, light);

            if (!layers) continue;

            submitFace(face, 0.002d, LAYER_1, poseStack, buffers,
                    center, color21, color22, uBaseLayer1, vBaseLayer1, facing, light);

            submitFace(face, 0.004d, LAYER_2, poseStack, buffers,
                    center, color21, color22, uBaseLayer2, vBaseLayer2, facing, light);

            submitFace(face, 0.004d, LAYER_3, poseStack, buffers,
                    center, color21, color22, uBaseLayer3, vBaseLayer3, facing, light);

            submitFace(face, 0.004d, LAYER_4, poseStack, buffers,
                    center, color21, color22, uBaseLayer4, vBaseLayer4, facing, light);
        }

        poseStack.popPose();
    }

}