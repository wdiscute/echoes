package com.wdiscute.echoes.wisps;

import com.mojang.blaze3d.vertex.PoseStack;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.blocks.lantern.PrismaLanternRenderer;
import com.wdiscute.echoes.souls.SoulModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class WispLanternRenderer implements BlockEntityRenderer<WispLanternBlockEntity>
{
    //wisps around each lantern
    public static final int WISPS = 6;

    SoulModel model;

    public WispLanternRenderer(BlockEntityRendererProvider.Context context)
    {
        model = new SoulModel(context.bakeLayer(SoulModel.LAYER_LOCATION));
    }

    //position of a wisp swinging around the middle of the lantern, from the corner of the block
    public static Vec3 circle(int wisp, float time, boolean hanging)
    {
        float angle = wisp * 1.7F + time * (0.09F + wisp * 0.006F);

        //how far out it swings
        float radius = 0.75F + Mth.sin(time * 0.031F + wisp * 2.1F) * 0.25F;

        //0 goes straight through the middle, higher goes around it
        float width = 0.35F + Mth.sin(time * 0.023F + wisp * 1.3F) * 0.35F;

        //fast near the middle, slow at the ends, each swing in a new direction
        Vec3 pos = new Vec3(Mth.cos(angle) * radius, 0, Mth.sin(angle) * radius * width)
                .yRot(angle * -0.3F)
                .xRot(wisp * 1.3F + time * 0.007F)
                .yRot(wisp * 2.1F + time * 0.011F);

        double y = pos.y;

        //flattens above the floor
        if (!hanging && y < 0)
            y = y / (1 - y / 0.2);

        //flattens below the ceiling
        if (hanging && y > 0)
            y = y / (1 + y / 0.7);

        return new Vec3(0.5 + pos.x, 0.25 + y, 0.5 + pos.z);
    }

    @Override
    public AABB getRenderBoundingBox(WispLanternBlockEntity be)
    {
        return new AABB(be.getBlockPos()).inflate(1);
    }

    @Override
    public void render(WispLanternBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay)
    {
        boolean hanging = be.getBlockState().getValue(LanternBlock.HANGING);

        //ticks since the wisps left
        float elapsed = be.getLevel().getGameTime() - be.freedAt + partialTick;

        //lit for players that freed it
        if (be.getLevel().dimension().equals(Echoes.TIMELESS) && be.wisp != null && WispAPI.has(Minecraft.getInstance().player, be.wisp))
        {
            //fades in while the wisps go inside
            float glow = Mth.clamp((elapsed - 98) / 17, 0, 1);
            if (glow == 0) return;

            PrismaLanternRenderer.renderGlass(be.getBlockPos(), hanging, poseStack, bufferSource, LightTexture.FULL_BRIGHT,
                    0xFFffb65c, 0xFFf0782c, 0xFFffe6b8, 0xFFffcb8a, (int) (glow * 255));
            return;
        }

        float scale = 0.3F;

        //wisps are particles during the flight, then grow back for players that didn't free them
        if (elapsed >= 1)
            scale = 0.3F * Mth.clamp((elapsed - 115) / 20, 0, 1);
        if (scale == 0) return;

        float time = be.getLevel().getGameTime() % 24000 + partialTick;

        for (int i = 0; i < WISPS; i++)
        {
            Vec3 pos = circle(i, time, hanging);
            Vec3 direction = circle(i, time + 0.5F, hanging).subtract(pos);

            poseStack.pushPose();
            poseStack.translate(pos.x, pos.y, pos.z);
            model.renderSoul(poseStack, bufferSource, SoulModel.WISP_TEXTURE_LOCATION, SoulModel.yawOf(direction), SoulModel.pitchOf(direction), scale, 1);
            poseStack.popPose();
        }
    }
}
