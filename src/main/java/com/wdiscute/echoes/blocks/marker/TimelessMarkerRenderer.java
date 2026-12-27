package com.wdiscute.echoes.blocks.marker;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.echoes.registry.ECEntities;
import com.wdiscute.echoes.timeless.TimelessProcessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.ClientHooks;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

public class TimelessMarkerRenderer implements BlockEntityRenderer<TimelessMarkerBlockEntity>
{
    private final Map<TimelessMarkerBlock.Type, Entity> previews = new EnumMap<>(TimelessMarkerBlock.Type.class);

    public TimelessMarkerRenderer(BlockEntityRendererProvider.Context context)
    {
    }

    @Override
    public void render(TimelessMarkerBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay)
    {
        TimelessMarkerBlock.Type type = blockEntity.getBlockState().getOptionalValue(TimelessMarkerBlock.TYPE).orElse(TimelessMarkerBlock.Type.SPAWN_POINT);
        Component text = type.getName();

        renderPreview(type, blockEntity.getBlockState(), blockEntity.getLevel(), partialTick, poseStack, bufferSource, packedOverlay);

        poseStack.pushPose();
        poseStack.translate(0.5D, -1.0D, 0.5D);

        renderNameTag(
                Minecraft.getInstance().player,
                text,
                poseStack,
                bufferSource,
                15728880,
                partialTick
        );

        poseStack.popPose();
    }

    //small version of what the marker spawns
    private void renderPreview(TimelessMarkerBlock.Type type, BlockState state, Level level, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedOverlay)
    {
        if (level == null) return;
        if (!state.hasProperty(TimelessMarkerBlock.FACING)) return;

        //same rotation they spawn with
        float yRot = state.getValue(TimelessMarkerBlock.FACING).toYRot();
        if (type == TimelessMarkerBlock.Type.HEART)
            yRot = TimelessProcessor.getYRot(state);

        poseStack.pushPose();
        poseStack.translate(0.5D, 1.0D, 0.5D);

        //chest
        if (type == TimelessMarkerBlock.Type.CHEST)
        {
            poseStack.translate(0, 0.25D, 0);
            poseStack.mulPose(Axis.YP.rotationDegrees(-yRot));
            Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(ECBlocks.CASKET.get()), ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, packedOverlay, poseStack, bufferSource, level, 0);
        }

        //entities
        Entity entity = getPreview(type, level);
        if (entity != null)
        {
            entity.setYRot(yRot);
            entity.yRotO = yRot;
            if (entity instanceof LivingEntity le)
            {
                le.yBodyRot = yRot;
                le.yBodyRotO = yRot;
                le.yHeadRot = yRot;
                le.yHeadRotO = yRot;
            }

            poseStack.scale(0.5F, 0.5F, 0.5F);
            EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
            dispatcher.setRenderShadow(false);
            dispatcher.render(entity, 0, 0, 0, yRot, partialTick, poseStack, bufferSource, LightTexture.FULL_BRIGHT);
            dispatcher.setRenderShadow(true);
        }

        poseStack.popPose();
    }

    private @Nullable Entity getPreview(TimelessMarkerBlock.Type type, Level level)
    {
        EntityType<?> entityType = switch (type)
        {
            case HEART -> ECEntities.SCULK_HEART.get();
            case GROUND_MELEE_ENEMY -> ECEntities.SCULKED.get();
            case GROUND_RANGED_ENEMY -> ECEntities.HOLLOWED.get();
            case FLYING_ENEMY -> ECEntities.WATCHER.get();
            case BOSS -> ECEntities.SCULKED_TRADER.get();
            case DUMMY -> ECEntities.DUMMY.get();
            case LANTERN -> ECEntities.LANTERN.get();
            default -> null;
        };
        if (entityType == null) return null;

        //new entities when the world changes
        Entity entity = previews.get(type);
        if (entity == null || entity.level() != level)
        {
            entity = entityType.create(level);
            previews.put(type, entity);
        }
        return entity;
    }

    protected void renderNameTag(Player entity, Component displayName, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, float partialTick)
    {
        LocalPlayer player = Minecraft.getInstance().player;
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        if(player == null || dispatcher == null)
            return;

        double d0 = dispatcher.distanceToSqr(entity);
        if (ClientHooks.isNameplateInRenderDistance(entity, d0))
        {
            Vec3 vec3 = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getViewYRot(partialTick));
            if (vec3 != null)
            {
                poseStack.pushPose();
                poseStack.translate(vec3.x, vec3.y + 0.5, vec3.z);
                poseStack.mulPose(dispatcher.cameraOrientation());
                poseStack.scale(0.025F, -0.025F, 0.025F);
                Matrix4f matrix4f = poseStack.last().pose();
                float f = Minecraft.getInstance().options.getBackgroundOpacity(0.25F);
                int j = (int) (f * 255.0F) << 24;
                Font font = Minecraft.getInstance().font;
                float f1 = (float) (-font.width(displayName) / 2);
                font.drawInBatch(
                        displayName, f1, 0, 553648127, false, matrix4f, bufferSource, Font.DisplayMode.SEE_THROUGH, j, packedLight
                );
                font.drawInBatch(displayName, f1, 0, -1, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, packedLight);

                poseStack.popPose();
            }
        }
    }
}
