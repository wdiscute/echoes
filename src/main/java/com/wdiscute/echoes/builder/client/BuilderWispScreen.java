package com.wdiscute.echoes.builder.client;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.network.ECSBWispIdPayload;
import com.wdiscute.echoes.wisps.WispLanternBlockEntity;
import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;

public class BuilderWispScreen extends BuilderScreen
{
    final WispLanternBlockEntity be;
    BuilderTextBox id;
    BuilderFlatButton save;

    public BuilderWispScreen(WispLanternBlockEntity be)
    {
        super(Component.translatable("block.echoes.wisp_lantern"), 280, 112);
        this.be = be;
    }

    @Override
    protected void init()
    {
        super.init();

        //id
        String text = be.wisp == null ? "" : be.wisp.toString();
        if (id != null)
            text = id.getValue();

        id = addRenderableWidget(new BuilderTextBox(font, panelX + 12, listY + 18, panelW - 24, Component.translatable("echoes.level_builder.wisp_id")));
        id.setMaxLength(200);
        id.setValue(text);
        setInitialFocus(id);

        //footer
        save = addFooterButton(CommonComponents.GUI_DONE, true, this::save);
        addFooterButton(CommonComponents.GUI_CANCEL, false, this::onClose);
    }

    //echoes is used when there's no namespace
    private @Nullable ResourceLocation getId()
    {
        if (id.getValue().isEmpty()) return null;
        if (id.getValue().contains(":")) return ResourceLocation.tryParse(id.getValue());
        return ResourceLocation.tryBuild(Echoes.MOD_ID, id.getValue());
    }

    private void save()
    {
        PacketDistributor.sendToServer(new ECSBWispIdPayload(be.getBlockPos(), getId()));
        onClose();
    }

    @Override
    protected void renderPanel(GuiGraphics guiGraphics, int mouseX, int mouseY)
    {
        save.active = getId() != null;
        ScreenUtils.text(guiGraphics, font, Component.translatable("echoes.level_builder.wisp_id_label"), panelX + 12, listY + 7, ConfigScreen.TEXT_DIM, false);
    }
}
