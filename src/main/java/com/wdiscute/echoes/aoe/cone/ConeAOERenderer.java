package com.wdiscute.echoes.aoe.cone;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.aoe.AOERenderer;
import net.minecraft.world.phys.Vec3;

public class ConeAOERenderer extends AOERenderer<ConeAOE>
{
    @Override
    protected void renderShape(ConeAOE aoe, PoseStack.Pose pose, VertexConsumer buffer, float progress, int alpha, int packedLight)
    {
        for (int i = 0; i < aoe.arc.size() - 1; i++)
        {
            Vec3 a = aoe.arc.get(i).scale(progress);
            Vec3 b = aoe.arc.get(i + 1).scale(progress);

            //triangle from the center, last vertex repeated
            vertex(buffer, pose, 0, 0, aoe.color, alpha, packedLight);
            vertex(buffer, pose, (float) a.x, (float) a.z, aoe.color, alpha, packedLight);
            vertex(buffer, pose, (float) b.x, (float) b.z, aoe.color, alpha, packedLight);
            vertex(buffer, pose, (float) b.x, (float) b.z, aoe.color, alpha, packedLight);
        }
    }
}
