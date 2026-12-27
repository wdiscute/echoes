package com.wdiscute.echoes.builder.client;

import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class BuilderTextBox extends EditBox
{
    public BuilderTextBox(Font font, int x, int y, int w, Component name)
    {
        super(font, x + 5, y + 5, w - 10, 10, name);
        setBordered(false);
        setMaxLength(40);
        setTextColor(ConfigScreen.TEXT);
        setHint(name.copy().withStyle(o -> o.withColor(ConfigScreen.TEXT_DIM)));
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick)
    {
        //background, underlined while typing
        ConfigScreen.rect(guiGraphics, getX() - 5, getY() - 5, getWidth() + 10, 18, isFocused() ? ConfigScreen.FIELD_HOVER : ConfigScreen.FIELD);
        if (isFocused())
            ScreenUtils.fill(guiGraphics, getX() - 4, getY() + 12, getWidth() + 8, 1, BuilderScreen.ACCENT);

        super.renderWidget(guiGraphics, mouseX, mouseY, partialTick);
    }

    //right click clears it
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button)
    {
        if (button == 1 && clicked(mouseX, mouseY))
        {
            setValue("");
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    //the padding can be clicked too
    @Override
    protected boolean clicked(double mouseX, double mouseY)
    {
        return visible && active && ConfigScreen.inside(mouseX, mouseY, getX() - 5, getY() - 5, getWidth() + 10, 18);
    }
}
