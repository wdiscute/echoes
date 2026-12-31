package com.wdiscute.echoes.souls;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.wdiscute.echoes.Echoes;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.phys.Vec3;

public class SoulModel extends Model
{
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(Echoes.rl("soul"), "main");
    public static final ResourceLocation TEXTURE_LOCATION = Echoes.rl("textures/entity/soul.png");
    public static final ResourceLocation WISP_TEXTURE_LOCATION = Echoes.rl("textures/entity/wisp.png");

    private final ModelPart root;

    public SoulModel(ModelPart root)
    {
        super(RenderType::entityTranslucent);
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition bb_main = partdefinition.addOrReplaceChild("bb_main", CubeListBuilder.create().texOffs(0, 11).addBox(-2.0F, -8.0F, 0.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

        PartDefinition cube_r1 = bb_main.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -4.0F, -1.0F, 4.0F, 4.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.0F, -4.0F, -1.0F, 0.0F, 3.1416F, 0.0F));

        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color)
    {
        root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }

    public static float yawOf(Vec3 direction)
    {
        return (float) Math.toDegrees(Math.atan2(direction.x, direction.z));
    }

    public static float pitchOf(Vec3 direction)
    {
        return (float) -Math.toDegrees(Math.asin(direction.normalize().y));
    }

    //soul at the pose's origin, head pointing along yaw and pitch
    public void renderSoul(PoseStack ps, MultiBufferSource bufferSource, ResourceLocation texture, float yaw, float pitch, float scale, float alpha)
    {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(yaw));
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        ps.scale(scale, scale, scale);
        ps.translate(0f, -1.125f, -0.22f);

        int color = FastColor.ARGB32.color((int) (alpha * 255), 0xFFFFFF);
        renderToBuffer(ps, bufferSource.getBuffer(renderType(texture)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
        ps.popPose();
    }
}
