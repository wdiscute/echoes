package com.wdiscute.echoes.entity.boss;

import com.wdiscute.echoes.entity.boss.sculkedtrader.SculkedTraderEntity;
import com.wdiscute.echoes.entity.boss.sculkedtrader.SculkedTraderModel;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

public class BossBar
{
    public static final int WIDTH = 240;
    public static final ScreenUtils.Image TRADER = new ScreenUtils.Image(SculkedTraderModel.TEXTURE_LOCATION, 128, 128);

    //health is split in layers that empty one after the other
    public static final int LAYER_HEALTH = 20;

    public static void render(GuiGraphics guiGraphics, Font font, SculkedTraderEntity boss, int x, int y, float partial)
    {
        float health = boss.getHealth();
        float smoothHealth = Mth.lerp(partial, boss.smoothHealthO, boss.smoothHealth);

        int[] colors = {0xff1fb8c4, 0xff2f6fd0, 0xff7a48d8};
        int[] outline = {0xff29dfeb, 0xff2f8fe0, 0xff8a6cf0, 0xff1a9c9c};
        int frame = 0xff5f8f96;
        int emblem = 0xff10262a;
        if (boss.enraged)
        {
            colors = new int[]{0xffc23a3a, 0xffd0782a, 0xffa8306e};
            outline = new int[]{0xffff5a4a, 0xffffb050, 0xffe0508a, 0xffb8864a};
            frame = 0xffb8864a;
            emblem = 0xff3a1216;
        }

        //background
        ScreenUtils.fill(guiGraphics, x, y, WIDTH, 10, 0xff0a1416);
        renderOutline(guiGraphics, x, y, outline);

        //arrow tip
        for (int i = 0; i < 6; i++)
            ScreenUtils.fill(guiGraphics, x + WIDTH + 1 + i, y - 1 + i, 1, 12 - 2 * i, getOutlineColor(WIDTH + 7, outline));

        //layer below, then the current one
        int layer = Math.max(Mth.ceil(health / LAYER_HEALTH) - 1, 0);
        int healthWidth = getLayerWidth(health, layer);
        if (layer > 0)
            ScreenUtils.fill(guiGraphics, x, y, WIDTH, 10, colors[(layer - 1) % colors.length]);
        ScreenUtils.fill(guiGraphics, x, y, healthWidth, 10, colors[layer % colors.length]);

        //health that was just lost
        int lostWidth = getLayerWidth(smoothHealth, layer) - healthWidth;
        if (lostWidth > 0)
            ScreenUtils.fill(guiGraphics, x + healthWidth, y, lostWidth, 10, 0xccffffff);

        //bright edge
        if (healthWidth > 0)
            ScreenUtils.fill(guiGraphics, x + healthWidth - 1, y, 1, 10, 0xffffffff);

        if (boss.invulnerable)
            renderInvulnerable(guiGraphics, font, x, y);

        //total health with a mark at 30%
        ScreenUtils.fill(guiGraphics, x, y + 13, 200, 3, 0xcc000000);
        ScreenUtils.fill(guiGraphics, x, y + 13, (int) (200 * health / boss.getMaxHealth()), 2, 0xff9a7fe8);
        ScreenUtils.fill(guiGraphics, x + 60, y + 12, 1, 4, 0xffffffff);

        //emblem with the trader's face
        renderDiamond(guiGraphics, x - 15, y + 5, 19, 0xff000000);
        renderDiamond(guiGraphics, x - 15, y + 5, 18, frame);
        renderDiamond(guiGraphics, x - 15, y + 5, 16, 0xff000000);
        renderDiamond(guiGraphics, x - 15, y + 5, 15, emblem);

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x - 22, y - 2, 0);
        guiGraphics.pose().scale(2, 2, 1);
        TRADER.render(guiGraphics, 0, 0, 7, 7, 7, 7);
        guiGraphics.pose().translate(-0.5f, -1, 0);
        TRADER.render(guiGraphics, 0, 0, 8, 44, 8, 5);
        guiGraphics.pose().popPose();

        //text
        ScreenUtils.text(guiGraphics, font, boss.getDisplayName(), x + 4, y - 11, 0xffff6e6e, true);
        ScreenUtils.centeredText(guiGraphics, font, Mth.ceil(health) + "/" + Mth.ceil(boss.getMaxHealth()), x + WIDTH / 2, y + 1, 0xffffffff, true);

        String layers = "x" + (layer + 1);
        ScreenUtils.text(guiGraphics, font, layers, x + WIDTH - 4 - font.width(layers), y + 1, 0xffffffff, true);

        if (boss.enraged)
            ScreenUtils.centeredText(guiGraphics, font, Component.translatable("echoes.boss.enraged"), x - 15, y + 26, 0xffff5a5a, true);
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
        ScreenUtils.text(guiGraphics, font, text, x + WIDTH - font.width(text), y + 14, 0xffc8d2d7, true);
    }

    private static int getLayerWidth(float health, int layer)
    {
        return (int) (WIDTH * Mth.clamp(health / LAYER_HEALTH - layer, 0, 1));
    }

    //animated gradient line around the bar, clockwise from the top left
    private static void renderOutline(GuiGraphics guiGraphics, int x, int y, int[] colors)
    {
        int length = WIDTH + 2;

        //top and bottom
        for (int i = 0; i < length; i++)
        {
            ScreenUtils.fill(guiGraphics, x - 1 + i, y - 1, 1, 1, getOutlineColor(i, colors));
            ScreenUtils.fill(guiGraphics, x + WIDTH - i, y + 10, 1, 1, getOutlineColor(length + 10 + i, colors));
        }

        //right and left
        for (int i = 0; i < 10; i++)
        {
            ScreenUtils.fill(guiGraphics, x + WIDTH, y + i, 1, 1, getOutlineColor(length + i, colors));
            ScreenUtils.fill(guiGraphics, x - 1, y + 9 - i, 1, 1, getOutlineColor(length * 2 + 10 + i, colors));
        }
    }

    //color at a distance along the outline, loops every 4 seconds
    private static int getOutlineColor(int distance, int[] colors)
    {
        int perimeter = (WIDTH + 2) * 2 + 20;
        return ScreenUtils.gradient(System.currentTimeMillis() + distance * 4000L / perimeter, 1000, colors);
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
