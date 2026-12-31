package com.wdiscute.echoes.souls;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class LingeringSoulsRenderer extends EntityRenderer<LingeringSoulsEntity>
{
    private final SoulModel model;

    public LingeringSoulsRenderer(EntityRendererProvider.Context context)
    {
        super(context);
        model = new SoulModel(context.bakeLayer(SoulModel.LAYER_LOCATION));
    }

    @Override
    public void render(LingeringSoulsEntity entity, float entityYaw, float partialTick, PoseStack ps, MultiBufferSource bufferSource, int packedLight)
    {
        float age = entity.getAge(partialTick);

        //fades out over the last second
        float alpha = Mth.clamp((LingeringSoulsEntity.LIFETIME - age) / 20, 0, 1);

        for (int i = 0; i < entity.souls; i++)
        {
            Vec3 pos = entity.getSoulPosition(i, age);
            Vec3 direction = entity.getSoulPosition(i, age + 1).subtract(pos);

            ps.pushPose();
            ps.translate(pos.x - entity.getX(), pos.y - entity.getY(), pos.z - entity.getZ());
            model.renderSoul(ps, bufferSource, SoulModel.TEXTURE_LOCATION, SoulModel.yawOf(direction), SoulModel.pitchOf(direction), 1, alpha);
            ps.popPose();
        }

        super.render(entity, entityYaw, partialTick, ps, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(LingeringSoulsEntity entity)
    {
        return SoulModel.TEXTURE_LOCATION;
    }
}
