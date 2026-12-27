package com.wdiscute.echoes.builder.client;

import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class BuilderConfirmScreen extends BuilderScreen
{
    final Screen parent;
    final Component info;
    final Component confirm;
    final Runnable action;

    public BuilderConfirmScreen(Screen parent, Component title, Component info, Component confirm, Runnable action)
    {
        super(title, 280, 100);
        this.parent = parent;
        this.info = info;
        this.confirm = confirm;
        this.action = action;
    }

    @Override
    protected void init()
    {
        super.init();
        addFooterButton(confirm, true, () ->
        {
            minecraft.setScreen(parent);
            action.run();
        });
        addFooterButton(CommonComponents.GUI_CANCEL, false, this::onClose);
    }

    @Override
    protected void renderPanel(GuiGraphics guiGraphics, int mouseX, int mouseY)
    {
        ScreenUtils.centeredText(guiGraphics, font, info, width / 2, listY + listH / 2 - 4, ConfigScreen.TEXT, false);
    }

    @Override
    public void onClose()
    {
        minecraft.setScreen(parent);
    }
}
