package com.wdiscute.echoes.builder.client;

import com.wdiscute.echoes.ECConfig;
import com.wdiscute.echoes.builder.BuilderLevel;
import com.wdiscute.echoes.network.ECCBBuilderOverlayPayload;
import com.wdiscute.echoes.registry.ECKeyMappings;
import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;

public class BuilderOverlayLayer implements LayeredDraw.Layer
{
    //level the player is in
    public static ECCBBuilderOverlayPayload info = null;

    //where it was last drawn
    static int x = 0;
    static int y = 0;
    static int width = 0;
    static int height = 98;

    //where it was grabbed
    static boolean dragging = false;
    static double grabX = 0;
    static double grabY = 0;

    private static boolean isVisible()
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        if (mc.options.hideGui) return false;
        if (mc.getDebugOverlay().showDebugScreen()) return false;
        if (!BuilderClient.isInBuilder()) return false;
        return info != null;
    }

    //called while the chat is open
    public static boolean startDrag(double mouseX, double mouseY)
    {
        if (!isVisible()) return false;
        if (!ConfigScreen.inside(mouseX, mouseY, x, y, width, height)) return false;

        dragging = true;
        grabX = mouseX - x;
        grabY = mouseY - y;
        return true;
    }

    public static boolean drag(double mouseX, double mouseY)
    {
        if (!dragging) return false;

        Minecraft mc = Minecraft.getInstance();
        ECConfig.BUILDER_OVERLAY_X.set(Mth.clamp((int) (mouseX - grabX), 0, Math.max(0, mc.getWindow().getGuiScaledWidth() - width)));
        ECConfig.BUILDER_OVERLAY_Y.set(Mth.clamp((int) (mouseY - grabY), 0, Math.max(0, mc.getWindow().getGuiScaledHeight() - height)));
        return true;
    }

    public static void stopDrag()
    {
        if (!dragging) return;

        //saves the whole config
        dragging = false;
        ECConfig.BUILDER_OVERLAY_X.save();
    }

    @Override
    public void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker)
    {
        if (!isVisible()) return;

        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        boolean prisma = BuilderLevel.isPrismaSide(mc.player.blockPosition());
        Component prismaName = Component.translatable("echoes.level_builder.overlay.prisma").withColor(0xFFB9A5FF);
        Component sculkName = Component.translatable("echoes.level_builder.overlay.sculk").withColor(0xFF2FC4B2);

        List<Component> lines = List.of(
                Component.translatable("echoes.level_builder.overlay.side", prisma ? prismaName : sculkName),
                Component.translatable("echoes.level_builder.overlay.objective", info.objective().getName()),
                Component.translatable("echoes.level_builder.overlay.enemies", info.enemies()),
                Component.translatable("echoes.level_builder.overlay.chests", info.chests()));

        List<Component> keys = List.of(
                Component.translatable("echoes.level_builder.overlay.menu", ECKeyMappings.BUILDER_MENU.getTranslatedKeyMessage().copy().withColor(ConfigScreen.TEXT)),
                Component.translatable("echoes.level_builder.overlay.switch_side", ECKeyMappings.BUILDER_SWITCH_SIDE.getTranslatedKeyMessage().copy().withColor(ConfigScreen.TEXT), prisma ? sculkName : prismaName));

        //as wide as the longest line
        int w = font.width(info.name());
        for (Component line : lines)
            w = Math.max(w, font.width(line));
        for (Component line : keys)
            w = Math.max(w, font.width(line));

        //always inside the screen
        width = w + 16;
        x = Mth.clamp(ECConfig.BUILDER_OVERLAY_X.get(), 0, Math.max(0, guiGraphics.guiWidth() - width));
        y = Mth.clamp(ECConfig.BUILDER_OVERLAY_Y.get(), 0, Math.max(0, guiGraphics.guiHeight() - height));

        //panel, lighter when it can be grabbed
        double mouseX = mc.mouseHandler.xpos() * guiGraphics.guiWidth() / mc.getWindow().getScreenWidth();
        double mouseY = mc.mouseHandler.ypos() * guiGraphics.guiHeight() / mc.getWindow().getScreenHeight();
        ConfigScreen.rect(guiGraphics, x, y, width, height, ConfigScreen.PANEL);
        if (mc.screen instanceof ChatScreen && (dragging || ConfigScreen.inside(mouseX, mouseY, x, y, width, height)))
            ConfigScreen.rect(guiGraphics, x, y, width, height, 0x20FFFFFF);

        //name
        ScreenUtils.text(guiGraphics, font, Component.literal(info.name()), x + 8, y + 6, ConfigScreen.TEXT, false);
        ScreenUtils.fill(guiGraphics, x + 8, y + 17, w, 1, ConfigScreen.LINE);

        //level info
        for (int i = 0; i < lines.size(); i++)
            ScreenUtils.text(guiGraphics, font, lines.get(i), x + 8, y + 22 + i * 11, ConfigScreen.TEXT, false);

        //keys
        ScreenUtils.fill(guiGraphics, x + 8, y + 67, w, 1, ConfigScreen.LINE);
        for (int i = 0; i < keys.size(); i++)
            ScreenUtils.text(guiGraphics, font, keys.get(i), x + 8, y + 72 + i * 11, ConfigScreen.TEXT_DIM, false);
    }
}
