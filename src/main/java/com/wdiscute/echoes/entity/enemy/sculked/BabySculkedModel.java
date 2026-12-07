package com.wdiscute.echoes.entity.enemy.sculked;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.Echoes;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.monster.Zombie;

public class BabySculkedModel extends ZombieModel<Zombie>
{
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(Echoes.rl("baby_sculked"), "main");

    public BabySculkedModel(ModelPart root)
    {
        super(root);
    }

    public static LayerDefinition createBodyLayer()
    {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16)
                .addBox(-2.0F, -2.5F, -1.0F, 4.0F, 5.0F, 2.0F), PartPose.offset(0.0F, 17.5F, 0.0F));

        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(3, 3).addBox(-3.0F, -6.25F, -3.0F, 6.0F, 6.0F, 6.0F)
                .texOffs(35, 3).addBox(-3.0F, -6.15F, -3.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.25F)), PartPose.offset(0.0F, 15.25F, 0.0F));

        //empty, the overlay is on the head
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(36, 16)
                .addBox(-1.0F, -0.5F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offset(-3.0F, 15.5F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(28, 16)
                .addBox(-1.0F, -0.5F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offset(3.0F, 15.5F, 0.0F));

        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(8, 16)
                .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offset(-1.0F, 20.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offset(1.0F, 20.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(Zombie entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch)
    {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        //baby part positions
        head.y = 15.25F;
        hat.copyFrom(head);
        body.y = 17.5F;

        //arms 3 out instead of 5
        rightArm.x *= 0.6F;
        rightArm.z *= 0.6F;
        leftArm.x *= 0.6F;
        leftArm.z *= 0.6F;
        rightArm.y = 15.5F;
        leftArm.y = 15.5F;

        rightLeg.y = 20.0F;
        leftLeg.y = 20.0F;
        rightLeg.z = 0.0F;
        leftLeg.z = 0.0F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color)
    {
        //no young scaling
        headParts().forEach(o -> o.render(poseStack, buffer, packedLight, packedOverlay, color));
        bodyParts().forEach(o -> o.render(poseStack, buffer, packedLight, packedOverlay, color));
    }
}
