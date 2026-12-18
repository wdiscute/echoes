package com.wdiscute.echoes.entity.npc.trader;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class SoulTraderRenderer extends EntityRenderer<SoulTraderEntity>
{
    public SoulTraderModel soulTraderModel;
    private final ItemRenderer itemRenderer;

    public SoulTraderRenderer(EntityRendererProvider.Context context)
    {
        super(context);
        soulTraderModel = new SoulTraderModel(context.getModelSet().bakeLayer(SoulTraderModel.LAYER_LOCATION));
        itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(SoulTraderEntity p_entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight)
    {
        super.render(p_entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);

        poseStack.pushPose();

        //floats around head height, bobbing
        double t = (System.nanoTime()) / 1_000_000_000.0;
        poseStack.translate(0, 0.6 + Math.sin(t * 1.10) / 10, 0);

        poseStack.mulPose(Axis.YP.rotationDegrees(180 - p_entity.getYRot()));
        poseStack.scale(-1, -1, 1);
        poseStack.translate(0, -1.501, 0);

        soulTraderModel.setupAnim(p_entity, 0, 0, p_entity.tickCount + partialTick, 0, 0);

        //todo fix light coords so it doesn't darken when entity is inside a block
        soulTraderModel.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityTranslucent(SoulTraderModel.TEXTURE_LOCATION)),
                packedLight, OverlayTexture.NO_OVERLAY, -1);

        //hammer drops from the sky into the right hand while forging
        if (p_entity.forgeAS.isStarted())
        {
            float time = p_entity.forgeAS.getAccumulatedTime() / 1000f;
            float height = 0;
            if (time < 0.5f)
                height = 4 * (1 - time / 0.5f) * (1 - time / 0.5f);

            renderHammer(poseStack, bufferSource, p_entity, packedLight, height, 1);
        }

        //hammer pops into the hand for a temper tap and shrinks away after
        if (p_entity.tapTicks > 0)
        {
            float length = 0.7f;
            if (p_entity.tapHeavyAS.isStarted())
                length = 0.8f;

            float left = (p_entity.tapTicks - partialTick) / 20f;
            float time = length - left;
            float scale = Math.max(0, Math.min(1, Math.min(time / 0.1f, left / 0.15f)));

            renderHammer(poseStack, bufferSource, p_entity, packedLight, 0, scale);
        }

        //hammer pops in above, drops into the hand, then gets tossed back up shrinking away
        if (p_entity.inspectAS.isStarted())
        {
            float time = p_entity.inspectAS.getAccumulatedTime() / 1000f;
            float height = 0;
            float scale = 1;

            //pops in
            if (time < 0.25f)
            {
                height = 1;
                scale = 1 - (1 - time / 0.25f) * (1 - time / 0.25f);
            }
            //drops into the hand
            else if (time < 0.6f)
                height = 1 - (time - 0.25f) / 0.35f * ((time - 0.25f) / 0.35f);
            //tossed up
            else if (time > 3.6f)
            {
                float toss = Math.min(1, (time - 3.6f) / 0.4f);
                height = 1.5f * (1 - (1 - toss) * (1 - toss));
                scale = 1 - toss;
            }

            renderHammer(poseStack, bufferSource, p_entity, packedLight, height, scale);
        }

        //diamond pops into the hand and shrinks away when pocketed
        if (p_entity.hideDiamondAS.isStarted())
        {
            float time = p_entity.hideDiamondAS.getAccumulatedTime() / 1000f;
            float scale = 0;
            if (time > 0.8f && time < 3.8f)
                scale = Math.min(1, Math.min((time - 0.8f) / 0.2f, (3.8f - time) / 0.2f));

            renderDiamond(poseStack, bufferSource, p_entity, packedLight, scale);
        }

        poseStack.popPose();
    }

    //mace in the right hand, raised by height blocks
    private void renderHammer(PoseStack poseStack, MultiBufferSource bufferSource, SoulTraderEntity p_entity, int packedLight, float height, float scale)
    {
        if (scale <= 0) return;

        poseStack.pushPose();
        soulTraderModel.root().translateAndRotate(poseStack);
        poseStack.translate(0, -height, 0);
        soulTraderModel.body.translateAndRotate(poseStack);
        soulTraderModel.rightArm.translateAndRotate(poseStack);
        poseStack.mulPose(Axis.XP.rotationDegrees(-90));
        poseStack.mulPose(Axis.YP.rotationDegrees(180));
        poseStack.translate(0, 0.125, -0.4375);
        poseStack.scale(scale, scale, scale);
        itemRenderer.renderStatic(new ItemStack(Items.MACE), ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, packedLight, OverlayTexture.NO_OVERLAY,
                poseStack, bufferSource, p_entity.level(), p_entity.getId());
        poseStack.popPose();
    }

    //small diamond held in front of the chest between both hands
    private void renderDiamond(PoseStack poseStack, MultiBufferSource bufferSource, SoulTraderEntity p_entity, int packedLight, float scale)
    {
        if (scale <= 0) return;

        poseStack.pushPose();
        soulTraderModel.root().translateAndRotate(poseStack);
        soulTraderModel.body.translateAndRotate(poseStack);
        poseStack.translate(0, -7.0F / 16, -6.0F / 16);
        poseStack.mulPose(Axis.ZP.rotationDegrees(180));
        //tilted up towards the face
        poseStack.mulPose(Axis.XP.rotationDegrees(-40));
        poseStack.scale(0.35F * scale, 0.35F * scale, 0.35F * scale);
        itemRenderer.renderStatic(new ItemStack(Items.DIAMOND), ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY,
                poseStack, bufferSource, p_entity.level(), p_entity.getId());
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(SoulTraderEntity entity)
    {
        return SoulTraderModel.TEXTURE_LOCATION;
    }
}
