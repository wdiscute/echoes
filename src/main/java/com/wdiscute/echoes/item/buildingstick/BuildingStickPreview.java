package com.wdiscute.echoes.item.buildingstick;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.Map;

public class BuildingStickPreview
{
    public static void render(RenderLevelStageEvent event)
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!(mc.player.getMainHandItem().getItem() instanceof BuildingStickItem)) return;

        //50 block range
        if (!(mc.player.pick(50, event.getPartialTick().getGameTimeDeltaPartialTick(true), false) instanceof BlockHitResult hit)) return;
        if (hit.getType() != HitResult.Type.BLOCK) return;

        PoseStack poseStack = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        VertexConsumer consumer = bufferSource.getBuffer(Sheets.translucentItemSheet());
        RandomSource random = RandomSource.create();

        for (Map.Entry<BlockPos, BlockState> entry : BuildingStickItem.getPlacements(mc.level, mc.player, hit, true).entrySet())
        {
            BlockPos pos = entry.getKey();
            BakedModel model = mc.getBlockRenderer().getBlockModel(entry.getValue());
            poseStack.pushPose();

            //0.3 sized block in the middle of its spot
            poseStack.translate(pos.getX() - camera.x + 0.35, pos.getY() - camera.y + 0.35, pos.getZ() - camera.z + 0.35);
            poseStack.scale(0.3f, 0.3f, 0.3f);

            //half transparent faces
            for (Direction direction : Direction.values())
                for (BakedQuad quad : model.getQuads(entry.getValue(), direction, random))
                    consumer.putBulkData(poseStack.last(), quad, 1, 1, 1, 0.5f, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

            //faces without a side
            for (BakedQuad quad : model.getQuads(entry.getValue(), null, random))
                consumer.putBulkData(poseStack.last(), quad, 1, 1, 1, 0.5f, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

            poseStack.popPose();
        }

        bufferSource.endBatch();
    }
}
