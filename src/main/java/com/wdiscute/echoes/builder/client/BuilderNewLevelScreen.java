package com.wdiscute.echoes.builder.client;

import com.wdiscute.echoes.network.ECSBBuilderActionPayload;
import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public class BuilderNewLevelScreen extends BuilderScreen
{
    final Screen parent;
    final List<ResourceLocation> templates;
    BuilderTextBox name;
    //0 is an empty level
    int template = 0;

    public BuilderNewLevelScreen(Screen parent, List<ResourceLocation> templates)
    {
        super(Component.translatable("echoes.level_builder.new"), 260, 156);
        this.parent = parent;
        this.templates = templates;
    }

    @Override
    protected void init()
    {
        super.init();

        //name
        String text = name == null ? "" : name.getValue();
        name = addRenderableWidget(new BuilderTextBox(font, panelX + 12, listY + 18, panelW - 24, Component.translatable("echoes.level_builder.name")));
        name.setValue(text);
        setInitialFocus(name);

        //what it starts from
        List<Component> options = new ArrayList<>();
        options.add(Component.translatable("echoes.level_builder.start_from.empty"));
        for (ResourceLocation id : templates)
            options.add(BuilderClient.getTemplateName(id));

        addRenderableWidget(new BuilderDropdown(panelX + 12, listY + 58, panelW - 24, Component.translatable("echoes.level_builder.start_from"), options, template, o -> template = o));

        //footer
        addFooterButton(Component.translatable("echoes.level_builder.create"), true, this::create);
        addFooterButton(CommonComponents.GUI_CANCEL, false, this::onClose);
    }

    private void create()
    {
        String id = template == 0 ? "" : templates.get(template - 1).toString();
        BuilderClient.send(new ECSBBuilderActionPayload(ECSBBuilderActionPayload.Action.CREATE, Util.NIL_UUID, name.getValue(), id, 0));
    }

    @Override
    protected void renderPanel(GuiGraphics guiGraphics, int mouseX, int mouseY)
    {
        ScreenUtils.text(guiGraphics, font, Component.translatable("echoes.level_builder.name_label"), panelX + 12, listY + 7, ConfigScreen.TEXT_DIM, false);
        ScreenUtils.text(guiGraphics, font, Component.translatable("echoes.level_builder.start_from"), panelX + 12, listY + 47, ConfigScreen.TEXT_DIM, false);
    }

    @Override
    public void onClose()
    {
        minecraft.setScreen(parent);
    }
}
