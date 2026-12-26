package com.wdiscute.echoes.aoe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.compat.IrisCompat;
import com.wdiscute.utils.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

public abstract class AOERenderer<T extends AbstractAOE<T>>
{
    //draws the shape on the ground with its corner points scaled by progress (0 to 1), y is always 0
    protected abstract void renderShape(T aoe, PoseStack.Pose pose, VertexConsumer buffer, float progress, int alpha, int packedLight);

    public void render(T aoe, PoseStack ps, MultiBufferSource bufferSource, Vec3 entityPos, float partial, int packedLight)
    {
        ps.pushPose();

        //follow linked smoothly instead of snapping to the tick position
        Entity attached = Minecraft.getInstance().level.getEntity(aoe.linkedEntityId);
        if (attached != null)
        {
            Vec3 target = aoe.getCenter(attached, partial);
            ps.translate(target.x - entityPos.x, target.y - entityPos.y, target.z - entityPos.z);
        }

        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityTranslucent(ResourceLocation.withDefaultNamespace("textures/misc/white.png")));
        float progress = aoe.getProgress(partial);

        //move up to avoid z fighting with the ground
        ps.translate(0, 0.01f, 0);

        //faint full shape until it triggers
        boolean shaders = ModList.get().isLoaded("iris") && IrisCompat.isShaderPackInUse();
        if (progress < 1)
            renderShape(aoe, ps.last(), buffer, 1f, shaders ? 172 : 72, packedLight);

        //move up to avoid z fighting between background and filling
        ps.translate(0, 0.01f, 0);

        renderShape(aoe, ps.last(), buffer, progress, aoe.getFillAlpha(partial), packedLight);

        ps.popPose();
    }

    protected static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float z, int color, int alpha, int packedLight)
    {
        buffer.addVertex(pose, x, 0f, z)
                .setColor(Utils.intToRed(color), Utils.intToGreen(color), Utils.intToBlue(color), alpha)
                .setUv(0, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(packedLight)
                .setNormal(pose, 0f, 1f, 0f);
    }
}
