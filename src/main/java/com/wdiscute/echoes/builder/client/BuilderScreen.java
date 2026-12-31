package com.wdiscute.echoes.builder.client;

import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;

public abstract class BuilderScreen extends Screen
{
    //same as the config screen
    public static final int ACCENT = 0xFF005249;

    final int maxW;
    final int maxH;
    public int panelX;
    public int panelY;
    public int panelW;
    public int panelH;
    //left side of the last footer button
    int footerX;
    //right side of the last footer button on the left
    int leftFooterX;
    //room for buttons at the bottom
    public boolean hasFooter = true;
    //darkens the world behind the panel
    public boolean darkBackground = true;
    //left side of the title and the room it has
    int titleX;
    int titleW;
    public @Nullable Component subtitle = Component.translatable("echoes.level_builder");

    //scrolling part of the panel
    public int listY;
    int listH;
    double scroll = 0;
    double scrollTarget = 0;
    boolean draggingScrollbar = false;
    long lastFrame = System.currentTimeMillis();

    public BuilderScreen(Component title, int maxW, int maxH)
    {
        super(title);
        this.maxW = maxW;
        this.maxH = maxH;
    }

    @Override
    protected void init()
    {
        panelW = Math.min(width - 20, maxW);
        panelH = Math.min(height - 20, maxH);
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
        titleX = panelX + 12;
        titleW = panelW - 24;
        footerX = panelX + panelW - 4;
        leftFooterX = panelX + 4;

        //between the header and the footer
        listY = panelY + 32;
        listH = getListEnd() - listY;
    }

    protected int getListEnd()
    {
        return panelY + panelH - (hasFooter ? 30 : 6);
    }

    //adds the button on the top right
    protected BuilderFlatButton addTopButton(Component text, Runnable action)
    {
        int w = font.width(text) + 12;
        titleW = panelW - w - 30;
        return addRenderableWidget(new BuilderFlatButton(text, false, panelX + panelW - 10 - w, panelY + 7, w, action));
    }

    //gray text with a line up to the end
    protected void renderHeader(GuiGraphics guiGraphics, String key, int y, int endX)
    {
        Component header = Component.translatable("echoes.level_builder." + key).withStyle(ChatFormatting.BOLD);
        int lineX = panelX + 18 + font.width(header);
        ScreenUtils.text(guiGraphics, font, header, panelX + 12, y + 4, ConfigScreen.TEXT_DIM, false);
        ScreenUtils.fill(guiGraphics, lineX, y + 8, endX - lineX, 1, ConfigScreen.LINE);
    }

    //adds buttons from right to left
    protected BuilderFlatButton addFooterButton(Component text, boolean primary, Runnable action)
    {
        int w = font.width(text) + 12;
        footerX -= w + 6;
        return addRenderableWidget(new BuilderFlatButton(text, primary, footerX, panelY + panelH - 24, w, action));
    }

    //adds buttons from left to right
    protected BuilderFlatButton addLeftFooterButton(Component text, boolean primary, Runnable action)
    {
        int w = font.width(text) + 12;
        int x = leftFooterX + 6;
        leftFooterX = x + w;
        return addRenderableWidget(new BuilderFlatButton(text, primary, x, panelY + panelH - 24, w, action));
    }

    protected static Tooltip tooltip(String key)
    {
        return Tooltip.create(Component.translatable("echoes.level_builder." + key + ".info"));
    }

    //everything besides the widgets and the list
    protected void renderPanel(GuiGraphics guiGraphics, int mouseX, int mouseY)
    {
    }

    //the mouse is outside the screen when it's not over the list
    protected void renderList(GuiGraphics guiGraphics, int y, int mouseX, int mouseY)
    {
    }

    protected int getListHeight()
    {
        return 0;
    }

    protected boolean clickList(int y, double mouseX, double mouseY)
    {
        return false;
    }

    private @Nullable BuilderDropdown getOpenDropdown()
    {
        for (GuiEventListener listener : children())
            if (listener instanceof BuilderDropdown dropdown && dropdown.open) return dropdown;

        return null;
    }

    private int getMaxScroll()
    {
        return Math.max(0, getListHeight() - listH);
    }

    private int getThumbHeight()
    {
        return Math.min(listH, Math.max(20, listH * listH / Math.max(1, getListHeight())));
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick)
    {
        //smooth scroll
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        scrollTarget = Mth.clamp(scrollTarget, 0, getMaxScroll());
        scroll = Mth.lerp(Math.min(1, dt * 14), scroll, scrollTarget);
        if (Math.abs(scroll - scrollTarget) < 0.2)
            scroll = scrollTarget;

        //background
        renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        if (darkBackground)
            ScreenUtils.fill(guiGraphics, 0, 0, width, height, 0xA0000000);

        //panel
        ConfigScreen.rect(guiGraphics, panelX - 1, panelY - 1, panelW + 2, panelH + 2, 0x60000000);
        ConfigScreen.rect(guiGraphics, panelX, panelY, panelW, panelH, ConfigScreen.PANEL);

        //header
        ScreenUtils.text(guiGraphics, font, getTitle(), titleX, panelY + (subtitle == null ? 12 : 8), ConfigScreen.TEXT, false, titleW);
        if (subtitle != null)
            ScreenUtils.text(guiGraphics, font, subtitle, titleX, panelY + 18, ConfigScreen.TEXT_DIM, false);
        ScreenUtils.fill(guiGraphics, panelX, panelY + 31, panelW, 1, ConfigScreen.LINE);

        //footer
        if (hasFooter)
            ScreenUtils.fill(guiGraphics, panelX, panelY + panelH - 30, panelW, 1, ConfigScreen.LINE);

        //nothing under an open dropdown is hovered
        BuilderDropdown dropdown = getOpenDropdown();
        int x = mouseX;
        if (dropdown != null && dropdown.overList(mouseX, mouseY))
            x = -1000;

        renderPanel(guiGraphics, x, mouseY);

        //list
        boolean overList = ConfigScreen.inside(x, mouseY, panelX, listY, panelW - 8, listH);
        guiGraphics.enableScissor(panelX, listY, panelX + panelW, listY + listH);
        renderList(guiGraphics, listY - (int) scroll, overList ? x : -1000, mouseY);
        guiGraphics.disableScissor();

        //scrollbar
        if (getMaxScroll() > 0)
        {
            int thumbY = listY + (int) ((listH - getThumbHeight()) * (scroll / getMaxScroll()));
            boolean hovered = draggingScrollbar || overScrollbar(x, mouseY);
            ScreenUtils.fill(guiGraphics, panelX + panelW - 5, thumbY, hovered ? 3 : 2, getThumbHeight(), hovered ? ConfigScreen.TEXT_DIM : ConfigScreen.LINE);
        }

        //widgets
        for (Renderable renderable : renderables)
            renderable.render(guiGraphics, x, mouseY, partialTick);

        //open dropdown
        if (dropdown != null)
        {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0, 0, 300);
            dropdown.renderList(guiGraphics, mouseX, mouseY);
            guiGraphics.pose().popPose();
        }
    }

    private boolean overScrollbar(double mouseX, double mouseY)
    {
        return getMaxScroll() > 0 && ConfigScreen.inside(mouseX, mouseY, panelX + panelW - 8, listY, 8, listH);
    }

    private void dragScrollbar(double mouseY)
    {
        scrollTarget = (mouseY - listY - getThumbHeight() / 2.0) / Math.max(1, listH - getThumbHeight()) * getMaxScroll();
        scrollTarget = Mth.clamp(scrollTarget, 0, getMaxScroll());
        scroll = scrollTarget;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button)
    {
        //open dropdowns take every click
        BuilderDropdown dropdown = getOpenDropdown();
        if (dropdown != null)
        {
            dropdown.clickList(mouseX, mouseY);
            return true;
        }

        if (button == 0 && overScrollbar(mouseX, mouseY))
        {
            draggingScrollbar = true;
            dragScrollbar(mouseY);
            return true;
        }

        if (button == 0 && ConfigScreen.inside(mouseX, mouseY, panelX, listY, panelW - 8, listH) && clickList(listY - (int) scroll, mouseX, mouseY))
        {
            ConfigScreen.playClick();
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY)
    {
        if (draggingScrollbar)
        {
            dragScrollbar(mouseY);
            return true;
        }

        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button)
    {
        draggingScrollbar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)
    {
        BuilderDropdown dropdown = getOpenDropdown();
        if (dropdown != null)
            dropdown.scrollList(scrollY);
        else
            scrollTarget = Mth.clamp(scrollTarget - scrollY * 24, 0, getMaxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers)
    {
        //escape closes the dropdown first
        BuilderDropdown dropdown = getOpenDropdown();
        if (dropdown != null && keyCode == GLFW.GLFW_KEY_ESCAPE)
        {
            dropdown.open = false;
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    //clicking on a focused text box keeps it focused
    @Override
    public void setFocused(@Nullable GuiEventListener listener)
    {
        if (listener != null && listener == getFocused()) return;
        super.setFocused(listener);
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }
}
