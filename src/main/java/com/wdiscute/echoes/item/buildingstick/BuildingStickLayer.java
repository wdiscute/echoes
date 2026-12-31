package com.wdiscute.echoes.item.buildingstick;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.network.ECSBBuildingStickModePayload;
import com.wdiscute.echoes.network.ECSBBuildingStickSizePayload;
import com.wdiscute.echoes.registry.ECKeyMappings;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

public class BuildingStickLayer implements LayeredDraw.Layer
{
    public static boolean isWheelOpen = false;

    @Override
    public void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker)
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (mc.options.hideGui) return;

        MouseHandler mouseHandler = mc.mouseHandler;
        int x = guiGraphics.guiWidth() / 2;
        int y = guiGraphics.guiHeight() / 2;
        boolean holdingStick = mc.player.getMainHandItem().getItem() instanceof BuildingStickItem;

        //mouse in gui coordinates
        double mouseX = mouseHandler.xpos() / mc.getWindow().getGuiScale();
        double mouseY = mouseHandler.ypos() / mc.getWindow().getGuiScale();

        //open while the key is held with the stick and no screen open
        boolean holdingWheel = holdingStick && mc.screen == null && ECKeyMappings.BUILDING_WHEEL.isDown();

        //opening, cursor starts in the middle
        if (holdingWheel && !isWheelOpen)
        {
            isWheelOpen = true;
            mouseHandler.releaseMouse();
            GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), mc.getWindow().getWidth() / 2.0, mc.getWindow().getHeight() / 2.0);
            mouseX = x;
            mouseY = y;
        }

        //closing, picks the hovered mode
        if (!holdingWheel && isWheelOpen)
        {
            isWheelOpen = false;

            if (mc.screen == null)
            {
                mouseHandler.grabMouse();

                BuildingStickSettings.Mode mode = getHoveredMode(mouseX, mouseY, x, y);
                if (holdingStick && mode != null)
                    PacketDistributor.sendToServer(new ECSBBuildingStickModePayload(mode));
            }
        }

        if (!holdingStick) return;
        if (mc.screen != null) return;

        BuildingStickSettings settings = BuildingStickItem.getSettings(mc.player.getMainHandItem());

        //wheel
        if (isWheelOpen)
        {
            mouseHandler.releaseMouse();

            //slices
            BuildingStickSettings.Mode hovered = getHoveredMode(mouseX, mouseY, x, y);
            double half = Math.PI / BuildingStickSettings.Mode.values().length;
            for (BuildingStickSettings.Mode mode : BuildingStickSettings.Mode.values())
            {
                int color = 0x88000000;
                if (mode == hovered)
                    color = 0x88ffffff;

                drawSlice(guiGraphics, x, y, getAngle(mode) - half + 0.03, getAngle(mode) + half - 0.03, color);
            }

            guiGraphics.flush();

            //mode names, current one in yellow
            for (BuildingStickSettings.Mode mode : BuildingStickSettings.Mode.values())
            {
                int color = 0xffffffff;
                if (mode == settings.mode())
                    color = 0xffffff55;

                int modeX = x + (int) (Math.cos(getAngle(mode)) * 62);
                int modeY = y + (int) (Math.sin(getAngle(mode)) * 62);
                ScreenUtils.centeredText(guiGraphics, mc.font, mode.getName(), modeX, modeY - 4, color, true);
            }

            //size -
            int minusColor = 0x88000000;
            if (isOver(mouseX, mouseY, x - 28, y - 8))
                minusColor = 0x88ffffff;

            ScreenUtils.fill(guiGraphics, x - 28, y - 8, 16, 16, minusColor);
            ScreenUtils.centeredText(guiGraphics, mc.font, Component.literal("-"), x - 20, y - 4, 0xffffffff, true);

            //size +
            int plusColor = 0x88000000;
            if (isOver(mouseX, mouseY, x + 12, y - 8))
                plusColor = 0x88ffffff;

            ScreenUtils.fill(guiGraphics, x + 12, y - 8, 16, 16, plusColor);
            ScreenUtils.centeredText(guiGraphics, mc.font, Component.literal("+"), x + 20, y - 4, 0xffffffff, true);

            //size
            ScreenUtils.centeredText(guiGraphics, mc.font, Component.literal(String.valueOf(settings.size())), x, y - 4, 0xffffffff, true);
            return;
        }

        //mode and size, floating pillars have no size
        Component text = Component.translatable("gui.echoes.building_stick.overlay", settings.mode().getName(), settings.size());
        if (settings.mode() == BuildingStickSettings.Mode.FLOATING_PILLAR)
            text = settings.mode().getName();

        guiGraphics.drawCenteredString(mc.font, text, x, y + 10, 0xFFFFFFFF);

        //placed block
        if (settings.mode().usesBlock())
            guiGraphics.renderItem(new ItemStack(BuildingStickItem.getPlaceBlock(mc.player, settings)), x - 8, y + 21);
    }

    public static void click()
    {
        Minecraft mc = Minecraft.getInstance();
        double mouseX = mc.mouseHandler.xpos() / mc.getWindow().getGuiScale();
        double mouseY = mc.mouseHandler.ypos() / mc.getWindow().getGuiScale();
        int x = mc.getWindow().getGuiScaledWidth() / 2;
        int y = mc.getWindow().getGuiScaledHeight() / 2;

        //size -
        if (isOver(mouseX, mouseY, x - 28, y - 8))
            PacketDistributor.sendToServer(new ECSBBuildingStickSizePayload(-1));

        //size +
        if (isOver(mouseX, mouseY, x + 12, y - 8))
            PacketDistributor.sendToServer(new ECSBBuildingStickSizePayload(1));
    }

    //16x16 button
    private static boolean isOver(double mouseX, double mouseY, int x, int y)
    {
        return mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
    }

    //ring slice between radius 32 and 90
    private static void drawSlice(GuiGraphics guiGraphics, int x, int y, double from, double to, int color)
    {
        VertexConsumer consumer = guiGraphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f pose = guiGraphics.pose().last().pose();

        //8 quads per slice
        for (int i = 0; i < 8; i++)
        {
            double a = from + (to - from) * i / 8;
            double b = from + (to - from) * (i + 1) / 8;
            consumer.addVertex(pose, x + (float) Math.cos(a) * 32, y + (float) Math.sin(a) * 32, 0).setColor(color);
            consumer.addVertex(pose, x + (float) Math.cos(b) * 32, y + (float) Math.sin(b) * 32, 0).setColor(color);
            consumer.addVertex(pose, x + (float) Math.cos(b) * 90, y + (float) Math.sin(b) * 90, 0).setColor(color);
            consumer.addVertex(pose, x + (float) Math.cos(a) * 90, y + (float) Math.sin(a) * 90, 0).setColor(color);
        }
    }

    //angle of the mode on the wheel, first one at the top
    private static double getAngle(BuildingStickSettings.Mode mode)
    {
        return mode.ordinal() * Math.PI * 2 / BuildingStickSettings.Mode.values().length - Math.PI / 2;
    }

    //mode of the slice the mouse is on, null inside the ring
    @Nullable
    private static BuildingStickSettings.Mode getHoveredMode(double mouseX, double mouseY, int x, int y)
    {
        double dx = mouseX - x;
        double dy = mouseY - y;
        if (dx * dx + dy * dy < 32 * 32) return null;

        double mouseAngle = Math.atan2(dy, dx);
        BuildingStickSettings.Mode closest = null;
        double closestDistance = 360;
        for (BuildingStickSettings.Mode mode : BuildingStickSettings.Mode.values())
        {
            double distance = Math.abs(Mth.wrapDegrees(Math.toDegrees(mouseAngle - getAngle(mode))));
            if (distance < closestDistance)
            {
                closest = mode;
                closestDistance = distance;
            }
        }

        return closest;
    }
}
