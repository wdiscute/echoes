package com.wdiscute.echoes;

import com.wdiscute.echoes.entity.boss.BossBar;
import com.wdiscute.echoes.entity.boss.BossBarInfo;
import com.wdiscute.echoes.entity.misc.specter.SpecterEmote;
import com.wdiscute.echoes.network.ECSBSpecterAttemptEmotePayload;
import com.wdiscute.echoes.registry.ECKeyMappings;
import com.wdiscute.echoes.souls.SoulsAPI;
import com.wdiscute.echoes.timeless.TimelessData;
import com.wdiscute.echoes.timeless.TimelessHearts;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class TimelessGUILayer implements LayeredDraw.Layer
{
    public static final ScreenUtils.Image SOUL_BAR_BACKGROUND = new ScreenUtils.Image(Echoes.rl("textures/gui/soul_bar_background.png"), 250, 20);
    public static final ScreenUtils.Image SOUL_BAR_PROGRESS = new ScreenUtils.Image(Echoes.rl("textures/gui/soul_bar_progress.png"), 250, 20);
    public static final ScreenUtils.Image SOUL_HEART_EMPTY = new ScreenUtils.Image(Echoes.rl("textures/gui/soul_heart_empty.png"), 9, 9);
    public static final ScreenUtils.Image SOUL_HEART_HALF = new ScreenUtils.Image(Echoes.rl("textures/gui/soul_heart_half.png"), 9, 9);
    public static final ScreenUtils.Image SOUL_HEART_FULL = new ScreenUtils.Image(Echoes.rl("textures/gui/soul_heart_full.png"), 9, 9);

    public long lastFrame = System.currentTimeMillis();
    public float smoothSouls = 0;
    private static final List<TimedItemStack> loot = new ArrayList<>();
    public static final int DEFAULT_LOOT_TIME = 70;

    public boolean isEmoteMenuOpen = false;

    //0 with no boss bar
    public static int bossBarBottom = 0;

    public static void addLoot(MaybeStack stack, boolean showNotif)
    {
        ItemStack itemStack = stack.toStack();
        if (!itemStack.isEmpty())
        {
            List<TimedItemStack> list = loot.stream().filter(o -> ItemStack.isSameItemSameComponents(o.stack, itemStack)).toList();
            if (list.isEmpty())
                loot.add(new TimedItemStack(itemStack, showNotif ? DEFAULT_LOOT_TIME : -1));
            else
            {
                list.getFirst().count += itemStack.getCount();
                list.getFirst().ticks = showNotif ? DEFAULT_LOOT_TIME : -1;
            }
        }
    }

    public static void tick(Level level)
    {
        loot.forEach(o -> o.ticks--);
    }

    public static void setLoot(List<MaybeStack> list)
    {
        loot.clear();

        for (MaybeStack maybeStack : list)
            addLoot(maybeStack, false);
    }

    private static class TimedItemStack
    {
        ItemStack stack;
        int ticks;
        int count;

        public TimedItemStack(ItemStack stack, int ticks)
        {
            this.stack = stack;
            this.ticks = ticks;
            this.count = stack.getCount();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker)
    {
        bossBarBottom = 0;

        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        if (Minecraft.getInstance().options.hideGui) return;

        TimelessData timelessData = TimelessData.get(player);
        TimelessHearts timelessHearts = TimelessHearts.get(player);

        if (!player.level().dimension().equals(Echoes.TIMELESS))
            return;

        int width = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int height = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        Font font = Minecraft.getInstance().font;

        int x = width / 2 - 125;
        int y = height - 37;

        int middleX = width / 2;
        int middleY = height / 2;

        //
        //                         ,--.     ,--.
        // ,---.   ,---.  ,--.,--. |  |     |  |-.   ,--,--. ,--.--.
        //(  .-'  | .-. | |  ||  | |  |     | .-. ' ' ,-.  | |  .--'
        //.-'  `) ' '-' ' '  ''  ' |  |     | `-' | \ '-'  | |  |
        //`----'   `---'   `----'  `--'      `---'   `--`--' `--'
        //

        if (!player.isSpectator() && !player.isCreative())
        {
            float smoothingTime = 0.2f;
            long now = System.currentTimeMillis();
            float t = Math.min((now - lastFrame) / 1000f / smoothingTime, 1.0f);
            smoothSouls = smoothSouls + (SoulsAPI.getSouls(player) - smoothSouls) * t;
            lastFrame = now;

            double percentageOfBar = SoulsAPI.getMaxSouls(player) / smoothSouls;
            int barWidth = (int) (180 / percentageOfBar);
            SOUL_BAR_BACKGROUND.render(guiGraphics, x, y);
            SOUL_BAR_PROGRESS.render(guiGraphics, x + 35, y, 35, 0, barWidth, 20);
        }

        //
        // ,--.                   ,--.
        // |  |  ,---.   ,---.  ,-'  '-.
        // |  | | .-. | | .-. | '-.  .-'
        // |  | ' '-' ' ' '-' '   |  |
        // `--'  `---'   `---'    `--'
        //

        List<TimedItemStack> filteredLoot = player.isCrouching() ? List.copyOf(loot) : (loot.stream().filter(o -> o.ticks > 0).toList());
        for (int i = 0; i < filteredLoot.size(); i++)
        {
            int cornerOffset = 10;
            TimedItemStack timedItemStack = filteredLoot.get(i);
            ItemStack stack = timedItemStack.stack;

            MutableComponent text = MutableComponent.create(stack.getHoverName().getContents());
            for (Component sibling : stack.getHoverName().getSiblings())
                text.append(sibling);
            text.append(Component.literal(" x" + timedItemStack.count));

            ScreenUtils.fill(guiGraphics,
                    cornerOffset - 5,
                    height - cornerOffset - 18 - i * 24, 30 + font.width(text.getVisualOrderText()),
                    20, ((int) (255 - 136 * Math.clamp(DEFAULT_LOOT_TIME - timedItemStack.ticks, 0, 20) / 20.0) << 24)
                        | ((int) (255 * (1 - Math.clamp(DEFAULT_LOOT_TIME - timedItemStack.ticks, 0, 20) / 20.0)) * 0x010101));

            ScreenUtils.text(guiGraphics, font, text,
                    cornerOffset + 20, height - cornerOffset - 12 - i * 24, 0xffffffff, true);

            ScreenUtils.item(guiGraphics, stack, cornerOffset, height - cornerOffset - 16 - i * 24);
        }

        //
        //                          ,--.     ,--.                                 ,--.
        //  ,---.   ,---.  ,--.,--. |  |     |  ,---.   ,---.   ,--,--. ,--.--. ,-'  '-.  ,---.
        // (  .-'  | .-. | |  ||  | |  |     |  .-.  | | .-. : ' ,-.  | |  .--' '-.  .-' (  .-'
        // .-'  `) ' '-' ' '  ''  ' |  |     |  | |  | \   --. \ '-'  | |  |      |  |   .-'  `)
        // `----'   `---'   `----'  `--'     `--' `--'  `----'  `--`--' `--'      `--'   `----'
        //

        if (!player.isSpectator() && !player.isCreative())
        {
            //render empty hearts overlay
            for (int i = 0; i < timelessHearts.soulHearts(); i++)
                SOUL_HEART_EMPTY.render(guiGraphics, x + 206 - 8 * (i % 10), y - 2 - (i / 10 * 10));

            //render full hearts
            int fullHearts = timelessHearts.soulHP() / 2;
            for (int i = 0; i < fullHearts; i++)
                SOUL_HEART_FULL.render(guiGraphics, x + 206 - 8 * (i % 10), y - 2 - (i / 10 * 10));

            //render last heart
            if (timelessHearts.soulHP() % 2 == 1)
                SOUL_HEART_HALF.render(guiGraphics, x + 206 - 8 * (fullHearts % 10), y - 2 - (fullHearts / 10 * 10));
        }

        //boss bars
        int bossY = 19;
        for (Entity entity : Minecraft.getInstance().level.entitiesForRendering())
        {
            if (entity instanceof BossBarInfo boss && isFighting(player, boss))
            {
                BossBar.render(guiGraphics, font, boss, middleX - 105, bossY, deltaTracker.getGameTimeDeltaPartialTick(true));
                bossBarBottom = bossY + 26;
                bossY += 60;
            }
        }

        //
        //   ,--.   ,--.
        // ,-'  '-. `--' ,--,--,--.  ,---.  ,--.--.
        // '-.  .-' ,--. |        | | .-. : |  .--'
        //   |  |   |  | |  |  |  | \   --. |  |
        //   `--'   `--' `--`--`--'  `----' `--'
        //

        //display time remaining if not Long.MAX_VALUE (isHub)
        if (timelessData.timeToExit() != Long.MAX_VALUE)
        {
            long ticksRemaining = timelessData.timeToExit() - player.level().getGameTime();

            if (ticksRemaining < 0) return;

            long seconds = ticksRemaining / 20;
            long minutes = seconds / 60;
            long remainingSeconds = seconds % 60;

            String time = String.format("%02d:%02d", minutes, remainingSeconds);

            //below the last boss's portrait, or above the action bar
            if (bossBarBottom > 0)
                ScreenUtils.centeredText(guiGraphics, font, Component.literal(time), middleX - 120, bossBarBottom, 0xffffffff, true);
            else
                ScreenUtils.centeredText(guiGraphics, font, Component.literal(time), middleX, height - 84, 0xffffffff, true);
        }

        if (timelessData.currentStage() > 0)
            ScreenUtils.centeredText(guiGraphics, font, Component.literal(timelessData.currentStage() + ""), width / 2, height - 39, 0xff5798c4, true);

        //
        //                             ,--.
        // ,---.  ,--,--,--.  ,---.  ,-'  '-.  ,---.      ,--,--,--.  ,---.  ,--,--,  ,--.,--.
        //| .-. : |        | | .-. | '-.  .-' | .-. :     |        | | .-. : |      \ |  ||  |
        //\   --. |  |  |  | ' '-' '   |  |   \   --.     |  |  |  | \   --. |  ||  | '  ''  '
        // `----' `--`--`--'  `---'    `--'    `----'     `--`--`--'  `----' `--''--'  `----'
        //

        Minecraft mc = Minecraft.getInstance();
        MouseHandler mouseHandler = mc.mouseHandler;

        //mouse in gui coordinates
        double mouseX = mouseHandler.xpos() / mc.getWindow().getGuiScale();
        double mouseY = mouseHandler.ypos() / mc.getWindow().getGuiScale();

        //open while the key is held as a spectator with no screen open
        boolean holdingEmote = player.isSpectator() && mc.screen == null && ECKeyMappings.EMOTE.isDown();

        //opening, cursor starts in the middle
        if (holdingEmote && !isEmoteMenuOpen)
        {
            isEmoteMenuOpen = true;
            mouseHandler.releaseMouse();
            GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), mc.getWindow().getWidth() / 2.0, mc.getWindow().getHeight() / 2.0);
            mouseX = middleX;
            mouseY = middleY;
        }

        //closing, plays the hovered emote
        if (!holdingEmote && isEmoteMenuOpen)
        {
            isEmoteMenuOpen = false;

            if (mc.screen == null)
            {
                mouseHandler.grabMouse();

                SpecterEmote emote = getHoveredEmote(mouseX, mouseY, middleX, middleY);
                if (player.isSpectator() && emote != null)
                    PacketDistributor.sendToServer(new ECSBSpecterAttemptEmotePayload(emote));
            }
        }

        if (isEmoteMenuOpen)
        {
            mouseHandler.releaseMouse();

            SpecterEmote hovered = getHoveredEmote(mouseX, mouseY, middleX, middleY);
            drawEmote(guiGraphics, font, SpecterEmote.SIX_SEVEN, middleX - 80, middleY - 80, hovered);
            drawEmote(guiGraphics, font, SpecterEmote.SPIN, middleX, middleY - 80, hovered);
            drawEmote(guiGraphics, font, SpecterEmote.HEAD_EXPLODE, middleX - 80, middleY, hovered);
            drawEmote(guiGraphics, font, SpecterEmote.POINT, middleX, middleY, hovered);

            ScreenUtils.outline(guiGraphics, middleX, middleY - 80, 1, 160, 0xff000000);
            ScreenUtils.outline(guiGraphics, middleX - 80, middleY, 160, 1, 0xff000000);
        }
        else if (player.isSpectator())
        {
            ScreenUtils.centeredText(guiGraphics, font, Component.translatable("echoes.emote.hint", ECKeyMappings.EMOTE.getTranslatedKeyMessage()),
                    middleX, height - 60, 0xffffffff, true);
        }
    }

    //aggroed players see the bar, spectators see it once anyone is aggroed
    private static boolean isFighting(LocalPlayer player, BossBarInfo boss)
    {
        if (player.isSpectator()) return !boss.getBossFighters().isEmpty();
        return boss.getBossFighters().contains(player.getUUID());
    }

    //emote of the quadrant the mouse is in, null when right on an axis
    @Nullable
    private static SpecterEmote getHoveredEmote(double mouseX, double mouseY, int middleX, int middleY)
    {
        if (mouseX < middleX && mouseY < middleY) return SpecterEmote.SIX_SEVEN;
        if (mouseX > middleX && mouseY < middleY) return SpecterEmote.SPIN;
        if (mouseX < middleX && mouseY > middleY) return SpecterEmote.HEAD_EXPLODE;
        if (mouseX > middleX && mouseY > middleY) return SpecterEmote.POINT;
        return null;
    }

    //one 80x80 quadrant of the wheel
    private static void drawEmote(GuiGraphics guiGraphics, Font font, SpecterEmote emote, int x, int y, @Nullable SpecterEmote hovered)
    {
        if (emote == hovered)
            ScreenUtils.fill(guiGraphics, x, y, 80, 80, 0x66ffffff);

        ScreenUtils.fill(guiGraphics, x, y, 80, 80, 0x33000000);
        ScreenUtils.centeredText(guiGraphics, font, Component.translatable("echoes.emote." + emote.getSerializedName()),
                x + 40, y + 40, 0xffffffff, true);
    }
}

