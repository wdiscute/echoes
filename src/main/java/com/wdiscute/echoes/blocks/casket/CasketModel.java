package com.wdiscute.echoes.blocks.casket;

import com.wdiscute.echoes.Echoes;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

public class CasketModel
{
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(Echoes.rl("casket"), "main");

    public static final ResourceLocation TEXTURE = Echoes.rl("textures/entity/casket.png");
    public static final ResourceLocation GLOW_TEXTURE = Echoes.rl("textures/entity/casket_glow.png");

    public final ModelPart root;
    public final ModelPart left;
    public final ModelPart right;

    public CasketModel(ModelPart root)
    {
        this.root = root;
        this.left = root.getChild("left");
        this.right = root.getChild("right");
    }

    public static LayerDefinition createBodyLayer()
    {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        //two halves of a 10px cube, both hinge on the bottom of the seam
        partdefinition.addOrReplaceChild("left", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -10.0F, -5.0F, 5.0F, 10.0F, 10.0F), PartPose.offset(0.0F, 24.0F, 0.0F));

        partdefinition.addOrReplaceChild("right", CubeListBuilder.create()
                .texOffs(32, 0).addBox(0.0F, -10.0F, -5.0F, 5.0F, 10.0F, 10.0F), PartPose.offset(0.0F, 24.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 32);
    }

    //open goes from 0 (closed) to 1 (fully open), gap pushes the halves apart in pixels
    public void setPose(float open, float gap)
    {
        float angle = open * (float) Math.toRadians(40);
        left.zRot = -angle;
        right.zRot = angle;
        left.x = -gap;
        right.x = gap;
    }
}
