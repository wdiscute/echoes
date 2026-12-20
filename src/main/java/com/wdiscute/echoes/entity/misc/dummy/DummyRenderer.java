package com.wdiscute.echoes.entity.misc.dummy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.libtooltips.Tooltips;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

import java.util.Locale;
import java.util.Optional;

public class DummyRenderer extends HumanoidMobRenderer<DummyEntity, DummyModel>
{
    public DummyRenderer(EntityRendererProvider.Context context)
    {
        super(context, new DummyModel(context.bakeLayer(ModelLayers.HUSK)), 0.5f);
    }

    @Override
    public void render(DummyEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight)
    {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);

        //stats over the head
        if (entity.total > 0)
        {
            poseStack.pushPose();
            poseStack.translate(0, entity.getBbHeight() + 0.85f, 0);
            poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
            poseStack.scale(0.025f, -0.025f, 0.025f);

            //total damage
            text(Component.translatable("echoes.dummy.total", Echoes.FORMAT.format(entity.total)), 0, 0xFFFFFFFF, poseStack, buffer);

            //time in combat, in 0.1 steps
            text(Component.translatable("echoes.dummy.time", String.format(Locale.ROOT, "%.1f", Math.floor(entity.getCombatTime(partialTicks) * 10) / 10)), 10, 0xFFFFFFFF, poseStack, buffer);

            //dps
            text(Component.translatable("echoes.dummy.dps", String.format(Locale.ROOT, "%.2f", entity.getDPS(partialTicks))), 20, 0xFFFFFFFF, poseStack, buffer);

            poseStack.popPose();
        }

        //damage numbers stacked in rows from the feet, in front of the dummy towards the camera
        long now = System.currentTimeMillis();
        entity.popups.removeIf(o -> now - o.time() >= DummyEntity.POPUP_MILLIS);

        for (DummyEntity.Popup popup : entity.popups)
        {
            poseStack.pushPose();
            poseStack.translate(0, 0.1f, 0);
            poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
            poseStack.translate(0, popup.row() * 0.1f, 0.5f);
            poseStack.scale(0.01f, -0.01f, 0.01f);

            //number inside the type's color tag
            String raw = I18n.get(EchoDamageType.translationKey(popup.type()));
            int split = raw.lastIndexOf(';') + 1;
            Component text = Tooltips.resolveTagsToComponent(raw.substring(0, split) + "+" + Echoes.FORMAT.format(popup.amount()) + " " + raw.substring(split));

            //fades from white to its colors over the first 500ms
            float fade = (now - popup.time()) / 500f;
            if (fade < 1)
            {
                MutableComponent faded = Component.empty();
                text.visit((style, part) ->
                {
                    int color = 0xFFFFFF;
                    if (style.getColor() != null)
                        color = style.getColor().getValue();

                    faded.append(Component.literal(part).withStyle(style.withColor(FastColor.ARGB32.lerp(fade, 0xFFFFFF, color))));
                    return Optional.empty();
                }, Style.EMPTY);
                text = faded;
            }

            text(text, 0, 0xFFFFFFFF, poseStack, buffer);

            poseStack.popPose();
        }
    }

    //centered text at the current pose
    private void text(Component text, float y, int color, PoseStack poseStack, MultiBufferSource buffer)
    {
        Font font = getFont();
        font.drawInBatch(text, -font.width(text) / 2f, y, color, true, poseStack.last().pose(), buffer, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
    }

    @Override
    public ResourceLocation getTextureLocation(DummyEntity entity)
    {
        return Echoes.rl("textures/entity/sculked.png");
    }
}
