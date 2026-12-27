package com.wdiscute.echoes.builder.client;

import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.List;

public class BuilderButton extends Button
{
    public BuilderButton(int x, int y)
    {
        super(x, y, 20, 20, Component.translatable("echoes.level_builder"), o -> BuilderClient.open(), DEFAULT_NARRATION);
        setTooltip(Tooltip.create(getMessage()));
    }

    //adds it to the right of another button of the screen
    public static void addNextTo(ScreenEvent.Init.Post event, String key)
    {
        for (GuiEventListener listener : List.copyOf(event.getListenersList()))
            if (listener instanceof Button button && button.getMessage().equals(Component.translatable(key)))
                event.addListener(new BuilderButton(button.getX() + button.getWidth() + 4, button.getY()));
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick)
    {
        super.renderWidget(guiGraphics, mouseX, mouseY, partialTick);
        ScreenUtils.item(guiGraphics, new ItemStack(ECBlocks.GLEEMSLATE_GRASS.get()), getX() + 2, getY() + 2);
    }

    //icon only
    @Override
    public void renderString(GuiGraphics guiGraphics, Font font, int color)
    {
    }
}
