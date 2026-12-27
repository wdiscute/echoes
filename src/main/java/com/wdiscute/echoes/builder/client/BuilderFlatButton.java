package com.wdiscute.echoes.builder.client;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;

import javax.annotation.Nullable;

public class BuilderFlatButton extends Button
{
    final boolean primary;
    //shown instead of the text
    @Nullable String icon = null;

    public BuilderFlatButton(Component text, boolean primary, int x, int y, int w, Runnable action)
    {
        super(x, y, w, 18, text, o -> action.run(), DEFAULT_NARRATION);
        this.primary = primary;
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick)
    {
        if (icon != null)
            drawIcon(guiGraphics, icon, getX(), getY(), isHoveredOrFocused(), isHoveredOrFocused() ? ConfigScreen.TEXT : ConfigScreen.TEXT_DIM);
        else
            draw(guiGraphics, getMessage(), getX(), getY(), getWidth(), primary, isHoveredOrFocused(), active);
    }

    //18 pixels wide button with an icon
    public static void drawIcon(GuiGraphics guiGraphics, String icon, int x, int y, boolean hovered, int color)
    {
        ConfigScreen.rect(guiGraphics, x, y, 18, 18, hovered ? ConfigScreen.FIELD_HOVER : ConfigScreen.FIELD);
        ScreenUtils.setColor(color);
        new ScreenUtils.Image(Echoes.rl("textures/gui/level_builder/" + icon + ".png"), 9, 9).render(guiGraphics, x + 4, y + 4);
    }

    public static void draw(GuiGraphics guiGraphics, Component text, int x, int y, int w, boolean primary, boolean hovered, boolean active)
    {
        Font font = Minecraft.getInstance().font;

        //background
        int color = hovered ? ConfigScreen.FIELD_HOVER : ConfigScreen.FIELD;
        if (primary)
            color = hovered ? FastColor.ARGB32.lerp(0.2f, BuilderScreen.ACCENT, 0xFFFFFFFF) : BuilderScreen.ACCENT;
        if (!active)
            color = 0x60000000;
        ConfigScreen.rect(guiGraphics, x, y, w, 18, color);

        //text
        ScreenUtils.centeredScrollingText(guiGraphics, font, text, x + w / 2, x + 3, x + w - 3, y + 5, active ? ConfigScreen.TEXT : ConfigScreen.TEXT_DIM, false);
    }
}
