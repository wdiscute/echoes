package com.wdiscute.echoes.aoe.circle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.aoe.AOERenderer;
import com.wdiscute.utils.Utils;

public class CircleAOERenderer extends AOERenderer<CircleAOE>
{
    @Override
    protected void renderShape(CircleAOE aoe, PoseStack.Pose pose, VertexConsumer buffer, float progress, int alpha, int packedLight)
    {
        int n = aoe.ring.size();
        for (int i = 0; i < n; i++)
        {
            Utils.Duo<Float, Float> a = aoe.ring.get(i);
            Utils.Duo<Float, Float> b = aoe.ring.get((i + 1) % n);

            //triangle from the center, quad format needs 4 verts so repeat the last
            vertex(buffer, pose, 0, 0, aoe.color, alpha, packedLight);
            vertex(buffer, pose, a.first() * progress, a.second() * progress, aoe.color, alpha, packedLight);
            vertex(buffer, pose, b.first() * progress, b.second() * progress, aoe.color, alpha, packedLight);
            vertex(buffer, pose, b.first() * progress, b.second() * progress, aoe.color, alpha, packedLight);
        }
    }
}
