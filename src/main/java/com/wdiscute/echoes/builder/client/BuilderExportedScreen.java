package com.wdiscute.echoes.builder.client;

import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class BuilderExportedScreen extends BuilderScreen
{
    final String file;

    public BuilderExportedScreen(String file)
    {
        super(Component.translatable("echoes.level_builder.exported"), 280, 110);
        this.file = file;
    }

    @Override
    protected void init()
    {
        super.init();
        addFooterButton(Component.translatable("echoes.level_builder.open_folder"), true, BuilderClient::openFolder);
        addFooterButton(CommonComponents.GUI_DONE, false, this::onClose);
    }

    @Override
    protected void renderPanel(GuiGraphics guiGraphics, int mouseX, int mouseY)
    {
        ScreenUtils.centeredText(guiGraphics, font, Component.literal("echoes_levels/" + file), width / 2, listY + listH / 2 - 11, ConfigScreen.TEXT, false);
        ScreenUtils.centeredText(guiGraphics, font, Component.translatable("echoes.level_builder.exported.info"), width / 2, listY + listH / 2 + 3, ConfigScreen.TEXT_DIM, false);
    }
}
