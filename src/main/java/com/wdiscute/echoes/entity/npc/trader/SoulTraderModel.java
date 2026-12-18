package com.wdiscute.echoes.entity.npc.trader;

import com.wdiscute.echoes.Echoes;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

public class SoulTraderModel extends HierarchicalModel<SoulTraderEntity>
{
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(Echoes.rl("soul_trader"), "main");

    public static final ResourceLocation TEXTURE_LOCATION = Echoes.rl("textures/entity/soul_trader.png");

    private final ModelPart root;
    public final ModelPart body;
    public final ModelPart rightArm;
    public final ModelPart leftArm;

    public SoulTraderModel(ModelPart root)
    {
        this.root = root;
        this.body = root.getChild("body");
        this.rightArm = body.getChild("right_arm");
        this.leftArm = body.getChild("left_arm");
    }

    public static LayerDefinition createBodyLayer()
    {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(19, 25).addBox(-2.5F, -10.0F, -2.5F, 5.0F, 10.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(25, 2).addBox(-1.5F, -10.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

        //head pivots at the neck
        body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(1, 2).addBox(-3.5F, -7.0F, -3.5F, 7.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(0, 16).addBox(-3.2F, -6.5F, -3.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -10.0F, 0.0F));

        //arms pivot at the shoulder
        body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(1, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(-5.5F, -11.0F, 0.0F));
        body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(1, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(5.5F, -11.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 40, 40);
    }

    @Override
    public ModelPart root()
    {
        return root;
    }

    @Override
    public void setupAnim(SoulTraderEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch)
    {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.animate(entity.idleAS, SoulTraderAnimations.IDLE, ageInTicks);
        this.animate(entity.lookAroundAS, SoulTraderAnimations.LOOK_AROUND, ageInTicks);
        this.animate(entity.stretchAS, SoulTraderAnimations.STRETCH, ageInTicks);
        this.animate(entity.knockAS, SoulTraderAnimations.KNOCK, ageInTicks);
        this.animate(entity.inspectAS, SoulTraderAnimations.INSPECT, ageInTicks);
        this.animate(entity.spinAS, SoulTraderAnimations.SPIN, ageInTicks);
        this.animate(entity.backflipAS, SoulTraderAnimations.BACKFLIP, ageInTicks);
        this.animate(entity.hideDiamondAS, SoulTraderAnimations.HIDE_DIAMOND, ageInTicks);
        this.animate(entity.cheerAS, SoulTraderAnimations.CHEER, ageInTicks);
        this.animate(entity.tapAS, SoulTraderAnimations.TAP, ageInTicks);
        this.animate(entity.tapSideAS, SoulTraderAnimations.TAP_SIDE, ageInTicks);
        this.animate(entity.tapHeavyAS, SoulTraderAnimations.TAP_HEAVY, ageInTicks);
        this.animate(entity.forgeAS, SoulTraderAnimations.FORGE, ageInTicks);
    }
}
