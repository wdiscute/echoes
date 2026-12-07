package com.wdiscute.echoes.entity.enemy.sculked;

import com.mojang.blaze3d.vertex.PoseStack;
import com.wdiscute.echoes.Echoes;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

public class SculkedRenderer extends ZombieRenderer
{
    private static final ResourceLocation SCULKED_LOCATION = Echoes.rl("textures/entity/sculked.png");
    private static final ResourceLocation BABY_SCULKED_LOCATION = Echoes.rl("textures/entity/sculked_baby.png");

    private final ZombieModel<Zombie> adultModel;
    private final ZombieModel<Zombie> babyModel;

    public SculkedRenderer(EntityRendererProvider.Context context)
    {
        super(context, ModelLayers.HUSK, ModelLayers.HUSK_INNER_ARMOR, ModelLayers.HUSK_OUTER_ARMOR);
        adultModel = model;
        babyModel = new BabySculkedModel(context.bakeLayer(BabySculkedModel.LAYER_LOCATION));
    }

    @Override
    public void render(Zombie entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight)
    {
        //baby model for babies
        model = entity.isBaby() ? babyModel : adultModel;
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie entity)
    {
        return entity.isBaby() ? BABY_SCULKED_LOCATION : SCULKED_LOCATION;
    }
}
