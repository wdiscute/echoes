package com.wdiscute.echoes.wisps;

import com.wdiscute.echoes.builder.client.BuilderFlatButton;
import com.wdiscute.echoes.network.ECSBWispFreePayload;
import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public class WispScreen extends Screen
{
    WispLanternBlockEntity be;

    public WispScreen(WispLanternBlockEntity be)
    {
        super(Component.translatable("block.echoes.wisp_lantern"));
        this.be = be;
    }

    @Override
    protected void init()
    {
        addRenderableWidget(new BuilderFlatButton(Component.translatable("gui.echoes.wisp_lantern.free"), true, width / 2 - 40, height / 2 + 4, 80, this::free));
    }

    private void free()
    {
        PacketDistributor.sendToServer(new ECSBWispFreePayload(be.getBlockPos()));
        onClose();
    }

    @Override
    public void tick()
    {
        //lantern is gone or too far
        if (be.isRemoved() || !minecraft.player.canInteractWithBlock(be.getBlockPos(), 1))
            onClose();
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick)
    {
        super.renderBackground(guiGraphics, mouseX, mouseY, partialTick);

        //panel
        ConfigScreen.rect(guiGraphics, width / 2 - 71, height / 2 - 31, 142, 62, 0x60000000);
        ConfigScreen.rect(guiGraphics, width / 2 - 70, height / 2 - 30, 140, 60, ConfigScreen.PANEL);

        //name
        ScreenUtils.centeredText(guiGraphics, font, title, width / 2, height / 2 - 18, ConfigScreen.TEXT, false);
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }
}
