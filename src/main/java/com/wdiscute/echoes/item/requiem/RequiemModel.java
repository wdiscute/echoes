package com.wdiscute.echoes.item.requiem;

import com.wdiscute.echoes.Echoes;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

public class RequiemModel
{
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(Echoes.rl("queens_requiem"), "main");
    public static final ResourceLocation TEXTURE = Echoes.rl("textures/entity/queens_requiem.png");

    public static final float ARC_X = 5.0F;
    public static final float ARC_RADIUS = 7.0F;
    public static final float CUBE_RADIUS = 10.5F;

    public final ModelPart frame;
    public final ModelPart limbs;
    public final ModelPart bolt;
    public final ModelPart cube;

    public RequiemModel(ModelPart root)
    {
        frame = root.getChild("frame");
        limbs = root.getChild("limbs");
        bolt = root.getChild("bolt");
        cube = root.getChild("cube");
    }

    public static LayerDefinition createBodyLayer()
    {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition root = meshdefinition.getRoot();

        root.addOrReplaceChild("frame", CubeListBuilder.create()
                .texOffs(0, 0).addBox(4.0F, -1.5F, -1.0F, 4.0F, 3.0F, 2.0F)
                .texOffs(0, 0).addBox(4.5F, 1.5F, -0.5F, 1.0F, 6.0F, 1.0F)
                .texOffs(0, 0).addBox(5.5F, 1.5F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(0, 0).addBox(4.5F, -7.5F, -0.5F, 1.0F, 6.0F, 1.0F)
                .texOffs(0, 0).addBox(5.5F, -4.5F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.ZERO);

        PartDefinition limbs = root.addOrReplaceChild("limbs", CubeListBuilder.create(), PartPose.ZERO);
        addArc(limbs, "upper", ARC_RADIUS, 1.2F, 95, 175, 6);
        addArc(limbs, "lower", ARC_RADIUS, 1.2F, 185, 265, 6);
        addArc(limbs, "upper_inner", ARC_RADIUS - 2.5F, 0.5F, 105, 165, 4);
        addArc(limbs, "lower_inner", ARC_RADIUS - 2.5F, 0.5F, 195, 255, 4);

        PartDefinition bolt = root.addOrReplaceChild("bolt", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -0.5F, -0.5F, 10.0F, 1.0F, 1.0F), PartPose.ZERO);
        bolt.addOrReplaceChild("tip", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(-6.5F, 0.0F, 0.0F, 0.0F, 0.0F, (float) Math.toRadians(45)));
        bolt.addOrReplaceChild("point", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-0.6F, -0.6F, -0.5F, 1.2F, 1.2F, 1.0F),
                PartPose.offsetAndRotation(-8.0F, 0.0F, 0.0F, 0.0F, 0.0F, (float) Math.toRadians(45)));

        root.addOrReplaceChild("cube", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-0.75F, -0.75F, -0.75F, 1.5F, 1.5F, 1.5F), PartPose.ZERO);

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    private static void addArc(PartDefinition parent, String name, float radius, float thickness, float fromDegrees, float toDegrees, int segments)
    {
        float step = (toDegrees - fromDegrees) / segments;
        float length = 2 * radius * (float) Math.sin(Math.toRadians(step / 2)) + 0.4F;

        for (int i = 0; i < segments; i++)
        {
            double angle = Math.toRadians(fromDegrees + step * (i + 0.5F));

            parent.addOrReplaceChild(name + "_" + i, CubeListBuilder.create()
                            .texOffs(0, 0).addBox(-length / 2, -thickness / 2, -0.5F, length, thickness, 1.0F),
                    PartPose.offsetAndRotation(
                            ARC_X + radius * (float) Math.cos(angle),
                            radius * (float) Math.sin(angle),
                            0.0F,
                            0.0F, 0.0F, (float) (angle + Math.PI / 2)));
        }
    }
}
