package com.wdiscute.echoes.aoe.donut;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.aoe.AOERenderer;
import com.wdiscute.utils.Utils;
import net.minecraft.util.Mth;

public class DonutAOERenderer extends AOERenderer<DonutAOE>
{
    @Override
    protected void renderShape(DonutAOE aoe, PoseStack.Pose pose, VertexConsumer buffer, float progress, int alpha, int packedLight)
    {
        int n = aoe.innerRing.size();
        for (int i = 0; i < n; i++)
        {
            int next = (i + 1) % n;
            Utils.Duo<Float, Float> inA = aoe.innerRing.get(i);
            Utils.Duo<Float, Float> inB = aoe.innerRing.get(next);
            Utils.Duo<Float, Float> outA = aoe.outerRing.get(i);
            Utils.Duo<Float, Float> outB = aoe.outerRing.get(next);

            //fills outwards from the inner ring
            float fillAx = Mth.lerp(progress, inA.first(), outA.first());
            float fillAz = Mth.lerp(progress, inA.second(), outA.second());
            float fillBx = Mth.lerp(progress, inB.first(), outB.first());
            float fillBz = Mth.lerp(progress, inB.second(), outB.second());

            vertex(buffer, pose, inA.first(), inA.second(), aoe.color, alpha, packedLight);
            vertex(buffer, pose, fillAx, fillAz, aoe.color, alpha, packedLight);
            vertex(buffer, pose, fillBx, fillBz, aoe.color, alpha, packedLight);
            vertex(buffer, pose, inB.first(), inB.second(), aoe.color, alpha, packedLight);
        }
    }
}
