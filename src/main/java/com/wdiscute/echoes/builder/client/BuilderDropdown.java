package com.wdiscute.echoes.builder.client;

import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.IntConsumer;

public class BuilderDropdown extends AbstractWidget
{
    final List<Component> options;
    final IntConsumer onPick;
    //shown when hovering each option, can be empty
    List<Component> tooltips = List.of();
    int selected;
    boolean open = false;
    //first option shown
    int scroll = 0;

    public BuilderDropdown(int x, int y, int w, Component name, List<Component> options, int selected, IntConsumer onPick)
    {
        super(x, y, w, 18, name);
        this.options = options;
        this.selected = selected;
        this.onPick = onPick;
    }

    //options that fit on the screen
    private int getRows()
    {
        int space = Minecraft.getInstance().getWindow().getGuiScaledHeight() - getY() - 28;
        return Math.min(options.size(), Math.max(1, space / 16));
    }

    public boolean overList(double mouseX, double mouseY)
    {
        return open && ConfigScreen.inside(mouseX, mouseY, getX(), getY() + 20, getWidth(), getRows() * 16 + 4);
    }

    //option under the mouse, -1 if none
    private int getOption(double mouseX, double mouseY)
    {
        if (!overList(mouseX, mouseY)) return -1;
        return scroll + Mth.clamp((int) (mouseY - getY() - 22) / 16, 0, getRows() - 1);
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick)
    {
        boolean highlighted = isHoveredOrFocused() || open;
        ConfigScreen.rect(guiGraphics, getX(), getY(), getWidth(), 18, highlighted ? ConfigScreen.FIELD_HOVER : ConfigScreen.FIELD);
        ScreenUtils.scrollingText(guiGraphics, Minecraft.getInstance().font, options.get(selected), getX() + 6, getX() + getWidth() - 18, getY() + 5, ConfigScreen.TEXT, false);
        ConfigScreen.icon(guiGraphics, "expanded", 6, 3, getX() + getWidth() - 10, getY() + 9, highlighted ? ConfigScreen.TEXT : ConfigScreen.TEXT_DIM);
    }

    public void renderList(GuiGraphics guiGraphics, int mouseX, int mouseY)
    {
        int y = getY() + 20;
        int h = getRows() * 16 + 4;
        int hovered = getOption(mouseX, mouseY);

        //background
        ConfigScreen.rect(guiGraphics, getX() - 1, y - 1, getWidth() + 2, h + 2, ConfigScreen.LINE);
        ConfigScreen.rect(guiGraphics, getX(), y, getWidth(), h, 0xFF14161A);

        for (int i = 0; i < getRows(); i++)
        {
            int option = i + scroll;
            int rowY = y + 2 + i * 16;

            //hover and selected marker
            if (option == hovered)
                ConfigScreen.rect(guiGraphics, getX() + 2, rowY, getWidth() - 4, 16, ConfigScreen.FIELD_HOVER);
            if (option == selected)
                ScreenUtils.fill(guiGraphics, getX() + 2, rowY + 4, 2, 8, BuilderScreen.ACCENT);

            ScreenUtils.scrollingText(guiGraphics, Minecraft.getInstance().font, options.get(option), getX() + 8, getX() + getWidth() - 8, rowY + 4,
                    option == hovered || option == selected ? ConfigScreen.TEXT : ConfigScreen.TEXT_DIM, false);
        }

        //scrollbar
        if (getRows() < options.size())
        {
            int thumbH = Math.max(8, (h - 4) * getRows() / options.size());
            int thumbY = y + 2 + (h - 4 - thumbH) * scroll / (options.size() - getRows());
            ScreenUtils.fill(guiGraphics, getX() + getWidth() - 4, thumbY, 2, thumbH, ConfigScreen.TEXT_DIM);
        }

        //tooltip
        if (hovered != -1 && hovered < tooltips.size())
            Minecraft.getInstance().screen.setTooltipForNextRenderPass(tooltips.get(hovered));
    }

    //picks an option or closes the list
    public void clickList(double mouseX, double mouseY)
    {
        int option = getOption(mouseX, mouseY);
        open = false;
        ConfigScreen.playClick();
        if (option != -1)
            pick(option);
    }

    public void scrollList(double amount)
    {
        scroll = Mth.clamp(scroll - (int) Math.signum(amount), 0, options.size() - getRows());
    }

    private void pick(int option)
    {
        if (option == selected) return;

        selected = option;
        onPick.accept(option);
    }

    private void openList()
    {
        open = true;
        scroll = Mth.clamp(selected - getRows() / 2, 0, options.size() - getRows());
    }

    @Override
    public void onClick(double mouseX, double mouseY)
    {
        openList();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers)
    {
        //enter and space toggle the list
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_SPACE)
        {
            if (open)
                open = false;
            else
                openList();
            return true;
        }

        //arrows change the option while it's open
        if (open && (keyCode == GLFW.GLFW_KEY_DOWN || keyCode == GLFW.GLFW_KEY_UP))
        {
            pick(Mth.clamp(selected + (keyCode == GLFW.GLFW_KEY_DOWN ? 1 : -1), 0, options.size() - 1));
            scroll = Mth.clamp(scroll, Math.max(0, selected - getRows() + 1), selected);
            return true;
        }

        return false;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output)
    {
        output.add(NarratedElementType.TITLE, CommonComponents.optionNameValue(getMessage(), options.get(selected)));
    }
}
