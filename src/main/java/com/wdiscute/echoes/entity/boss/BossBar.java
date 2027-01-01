package com.wdiscute.echoes.entity.boss;

import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

public class BossBar
{
    public static final int WIDTH = 240;

    //health is split in layers that empty one after the other
    public static final int LAYER_HEALTH = 50;

    public static void render(GuiGraphics guiGraphics, Font font, BossBarInfo boss, int x, int y, float partial)
    {
        float health = boss.getBossHealth();
        float maxHealth = boss.getBossMaxHealth();
        float smoothHealth = boss.getBossSmoothHealth(partial);

        int frame = 0xff034150;
        int emblem = 0xff10262a;
        if (boss.isBossEnraged())
        {
            frame = 0xffb8864a;
            emblem = 0xff3a1216;
        }

        //background
        ScreenUtils.fill(guiGraphics, x, y, WIDTH, 10, 0xff0a1416);
        ScreenUtils.outline(guiGraphics, x - 1, y - 1, WIDTH + 2, 12, frame);

        //arrow tip
        for (int i = 0; i < 6; i++)
            ScreenUtils.fill(guiGraphics, x + WIDTH + 1 + i, y - 1 + i, 1, 12 - 2 * i, frame);

        //layer below, then the current one
        int layer = Math.max(Mth.ceil(health / LAYER_HEALTH) - 1, 0);
        int healthWidth = getLayerWidth(health, layer);
        if (layer > 0)
            ScreenUtils.fill(guiGraphics, x, y, WIDTH, 10, getLayerColor(layer - 1));
        ScreenUtils.fill(guiGraphics, x, y, healthWidth, 10, getLayerColor(layer));

        //health that was just lost
        int lostWidth = getLayerWidth(smoothHealth, layer) - healthWidth;
        if (lostWidth > 0)
            ScreenUtils.fill(guiGraphics, x + healthWidth, y, lostWidth, 10, 0xccffffff);

        //bright edge
        if (healthWidth > 0)
            ScreenUtils.fill(guiGraphics, x + healthWidth - 1, y, 1, 10, 0xffffffff);

        if (boss.isBossImmune())
            renderInvulnerable(guiGraphics, font, x, y);

        //total health with a mark on each phase
        ScreenUtils.fill(guiGraphics, x, y + 13, WIDTH, 3, 0xcc000000);
        ScreenUtils.fill(guiGraphics, x, y + 13, (int) (WIDTH * health / maxHealth), 2, 0xff9a7fe8);
        for (float phase : boss.getBossPhases())
            ScreenUtils.fill(guiGraphics, x + Math.round(WIDTH * phase), y + 12, 1, 4, 0xffffffff);

        //emblem with the portrait
        renderDiamond(guiGraphics, x - 15, y + 5, 19, 0xff000000);
        renderDiamond(guiGraphics, x - 15, y + 5, 18, frame);
        renderDiamond(guiGraphics, x - 15, y + 5, 16, 0xff000000);
        renderDiamond(guiGraphics, x - 15, y + 5, 15, emblem);

        BossBarInfo.Portrait portrait = boss.getBossPortrait();
        ScreenUtils.Image image = new ScreenUtils.Image(portrait.texture(), portrait.textureWidth(), portrait.textureHeight());
        for (BossBarInfo.PortraitPart part : portrait.parts())
        {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(x - 15, y + 5, 0);
            guiGraphics.pose().scale(2, 2, 1);
            guiGraphics.pose().translate(part.x(), part.y(), 0);
            image.render(guiGraphics, 0, 0, part.u(), part.v(), part.width(), part.height());
            guiGraphics.pose().popPose();
        }

        //text
        ScreenUtils.text(guiGraphics, font, boss.getBossName(), x + 4, y - 11, 0xffff6e6e, true);
        ScreenUtils.centeredText(guiGraphics, font, Mth.ceil(health) + "/" + Mth.ceil(maxHealth), x + WIDTH / 2, y + 1, 0xffffffff, true);

        String layers = "x" + (layer + 1);
        ScreenUtils.text(guiGraphics, font, layers, x + WIDTH - 4 - font.width(layers), y + 1, 0xffffffff, true);

        if (boss.isBossEnraged())
            ScreenUtils.centeredText(guiGraphics, font, Component.translatable("echoes.boss.enraged"), x - 15, y + 36, 0xffff5a5a, true);
    }

    //grey cover with a shine moving across
    private static void renderInvulnerable(GuiGraphics guiGraphics, Font font, int x, int y)
    {
        long now = System.currentTimeMillis();
        ScreenUtils.fill(guiGraphics, x, y, WIDTH, 10, 0xaa8d9699);

        int shine = (int) (now / 6 % (WIDTH - 20));
        ScreenUtils.fillGradient(guiGraphics, x + shine, y, 10, 10, 0x00ffffff, 0x99ffffff, 0x99ffffff, 0x00ffffff);
        ScreenUtils.fillGradient(guiGraphics, x + shine + 10, y, 10, 10, 0x99ffffff, 0x00ffffff, 0x00ffffff, 0x99ffffff);

        //pulsing outline
        int alpha = (int) (170 + 85 * Math.sin(now / 150.0));
        ScreenUtils.outline(guiGraphics, x - 1, y - 1, WIDTH + 2, 12, FastColor.ARGB32.color(alpha, 0xffffff));

        Component text = Component.translatable("echoes.boss.immune");
        ScreenUtils.text(guiGraphics, font, text, x + WIDTH - font.width(text), y + 18, 0xffc8d2d7, true);
    }

    private static int getLayerWidth(float health, int layer)
    {
        return (int) (WIDTH * Mth.clamp(health / LAYER_HEALTH - layer, 0, 1));
    }

    //last layer is red, goes around the hue wheel every 20 layers
    private static int getLayerColor(int layer)
    {
        return FastColor.ARGB32.color(255, Mth.hsvToRgb(layer % 20 / 20f, 0.75f, 0.8f));
    }

    private static void renderDiamond(GuiGraphics guiGraphics, int centerX, int centerY, int radius, int color)
    {
        for (int i = -radius; i <= radius; i++)
        {
            int half = radius - Math.abs(i);
            ScreenUtils.fill(guiGraphics, centerX - half, centerY + i, half * 2 + 1, 1, color);
        }
    }
}
