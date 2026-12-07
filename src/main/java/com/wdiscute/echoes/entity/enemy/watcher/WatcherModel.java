package com.wdiscute.echoes.entity.enemy.watcher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.Echoes;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

public class WatcherModel extends EntityModel<WatcherEntity>
{
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(Echoes.rl("watcher"), "main");

    private final ModelPart body;
    private final ModelPart eye;

    //brighter the closer it is to firing
    private float glow = 0.75f;

    public WatcherModel(ModelPart root)
    {
        body = root.getChild("body");
        eye = root.getChild("eye");
    }

    public static LayerDefinition createBodyLayer()
    {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        //pivot in the middle, half a block above the feet
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .addBox(-8.0F, -8.0F, -8.0F, 16.0F, 16.0F, 16.0F), PartPose.offset(0.0F, 16.0F, 0.0F));

        //eye plate over the front face
        root.addOrReplaceChild("eye", CubeListBuilder.create()
                .addBox(-8.0F, -8.0F, -8.1F, 16.0F, 16.0F, 0.1F), PartPose.offset(0.0F, 16.0F, 0.0F));

        return LayerDefinition.create(mesh, 16, 16);
    }

    @Override
    public void prepareMobModel(WatcherEntity entity, float limbSwing, float limbSwingAmount, float partialTick)
    {
        glow = switch (entity.state)
        {
            case IDLE -> 0.75f;
            case CHARGING -> 0.75f + 0.25f * Math.min(1, (entity.stateTicks + partialTick) / WatcherEntity.CHARGE_TICKS);
            case LOCKED, FIRED -> 1f;
        };
    }

    @Override
    public void setupAnim(WatcherEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch)
    {
        //pitch only, the renderer handles yaw
        body.xRot = headPitch * Mth.DEG_TO_RAD;
        eye.xRot = headPitch * Mth.DEG_TO_RAD;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color)
    {
        body.render(poseStack, buffer, packedLight, packedOverlay, FastColor.ARGB32.multiply(color, shade(0xFF6A3DB8)));
        eye.render(poseStack, buffer, packedLight, packedOverlay, FastColor.ARGB32.multiply(color, shade(0xFFE59CFF)));
    }

    private int shade(int color)
    {
        int r = (int) (FastColor.ARGB32.red(color) * glow);
        int g = (int) (FastColor.ARGB32.green(color) * glow);
        int b = (int) (FastColor.ARGB32.blue(color) * glow);
        return FastColor.ARGB32.color(255, r, g, b);
    }
}
