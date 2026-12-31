package com.wdiscute.echoes.aoe.line;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.aoe.AOERenderer;
import net.minecraft.world.phys.Vec3;

public class LineAOERenderer extends AOERenderer<LineAOE>
{
    @Override
    protected void renderShape(LineAOE aoe, PoseStack.Pose pose, VertexConsumer buffer, float progress, int alpha, int packedLight)
    {
        Vec3 end = aoe.facing.scale(aoe.length * progress);
        Vec3 half = aoe.side.scale(aoe.width / 2);

        vertex(buffer, pose, (float) half.x, (float) half.z, aoe.color, alpha, packedLight);
        vertex(buffer, pose, (float) (end.x + half.x), (float) (end.z + half.z), aoe.color, alpha, packedLight);
        vertex(buffer, pose, (float) (end.x - half.x), (float) (end.z - half.z), aoe.color, alpha, packedLight);
        vertex(buffer, pose, (float) -half.x, (float) -half.z, aoe.color, alpha, packedLight);
    }
}
