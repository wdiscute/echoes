package com.wdiscute.echoes.builder.client;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.network.ECSBLevelFilePayload;
import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class BuilderImportScreen extends BuilderScreen
{
    final Screen parent;
    List<Path> files = List.of();
    Component info = Component.translatable("echoes.level_builder.import.info");

    public BuilderImportScreen(Screen parent)
    {
        super(Component.translatable("echoes.level_builder.import"), 320, 260);
        this.parent = parent;
    }

    @Override
    protected void init()
    {
        super.init();
        files = BuilderClient.getFiles();
        listY += 20;
        listH -= 20;

        addFooterButton(CommonComponents.GUI_BACK, false, this::onClose);
        addFooterButton(Component.translatable("echoes.level_builder.open_folder"), false, BuilderClient::openFolder);
    }

    private void importFile(Path path)
    {
        try
        {
            //too big to send
            if (Files.size(path) > ECSBLevelFilePayload.MAX_SIZE)
            {
                info = Component.translatable("echoes.level_builder.import.too_big");
                return;
            }

            BuilderClient.send(new ECSBLevelFilePayload(Files.readAllBytes(path)));
        }
        catch (IOException e)
        {
            Echoes.LOGGER.error("Could not read level file", e);
            info = Component.translatable("echoes.level_builder.import_failed");
        }
    }

    //files dragged into the window
    @Override
    public void onFilesDrop(List<Path> packs)
    {
        if (!packs.isEmpty())
            importFile(packs.getFirst());
    }

    @Override
    protected void renderPanel(GuiGraphics guiGraphics, int mouseX, int mouseY)
    {
        ScreenUtils.text(guiGraphics, font, info, panelX + 12, panelY + 39, ConfigScreen.TEXT_DIM, false, panelW - 24);
    }

    @Override
    protected int getListHeight()
    {
        return files.size() * 22 + 4;
    }

    @Override
    protected void renderList(GuiGraphics guiGraphics, int y, int mouseX, int mouseY)
    {
        for (int i = 0; i < files.size(); i++)
        {
            int rowY = y + i * 22;
            boolean hovered = ConfigScreen.inside(mouseX, mouseY, panelX + 10, rowY, panelW - 22, 20);
            ConfigScreen.rect(guiGraphics, panelX + 10, rowY, panelW - 22, 20, hovered ? 0x16FFFFFF : 0x0CFFFFFF);
            ScreenUtils.scrollingText(guiGraphics, font, Component.literal(files.get(i).getFileName().toString()), panelX + 18, panelX + panelW - 18, rowY + 6, ConfigScreen.TEXT, false);
        }
    }

    @Override
    protected boolean clickList(int y, double mouseX, double mouseY)
    {
        for (int i = 0; i < files.size(); i++)
        {
            if (ConfigScreen.inside(mouseX, mouseY, panelX + 10, y + i * 22, panelW - 22, 20))
            {
                importFile(files.get(i));
                return true;
            }
        }

        return false;
    }

    @Override
    public void onClose()
    {
        minecraft.setScreen(parent);
    }
}
