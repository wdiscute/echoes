package com.wdiscute.echoes.entity.misc.dummy;

import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

public class DummyModel extends HumanoidModel<DummyEntity>
{
    public DummyModel(ModelPart root)
    {
        super(root);
    }

    @Override
    public void setupAnim(DummyEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch)
    {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        //zombie arms like the sculked
        AnimationUtils.animateZombieArms(leftArm, rightArm, false, attackTime, ageInTicks);
    }
}
