package com.wdiscute.echoes;

import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.neoforged.neoforge.client.event.ViewportEvent;

public class RealityCrumbleLayer implements LayeredDraw.Layer
{
    public static final ScreenUtils.Image CRACKS_1 = new ScreenUtils.Image(Echoes.rl("textures/gui/reality_crumble/cracks_1.png"), 960, 540);
    public static final ScreenUtils.Image CRACKS_2 = new ScreenUtils.Image(Echoes.rl("textures/gui/reality_crumble/cracks_2.png"), 960, 540);
    public static final ScreenUtils.Image CRACKS_3 = new ScreenUtils.Image(Echoes.rl("textures/gui/reality_crumble/cracks_3.png"), 960, 540);
    public static final ScreenUtils.Image CRACKS_4 = new ScreenUtils.Image(Echoes.rl("textures/gui/reality_crumble/cracks_4.png"), 960, 540);

    public static long start = 0;
    public static int playedStage = 0;

    public static boolean healthHidden = false;
    public static float hiddenHealth = 0;

    @Override
    public void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker)
    {
        //real health back after the hearts drew empty
        LocalPlayer player = Minecraft.getInstance().player;
        if (healthHidden && player != null)
            player.setHealth(hiddenHealth);
        healthHidden = false;

        long elapsed = System.currentTimeMillis() - start;
        if (elapsed > 3500) return;

        int width = guiGraphics.guiWidth();
        int height = guiGraphics.guiHeight();

        //fades back in after the death goes through
        if (elapsed > 3000)
        {
            float fade = 1 - (elapsed - 3000) / 500f;
            ScreenUtils.fill(guiGraphics, 0, 0, width, height, FastColor.ARGB32.color((int) (fade * 255), 0));
            return;
        }

        float progress = elapsed / 3000f;

        //cracks spread in 4 stages
        int stage = 1;
        long stageStart = 0;
        ScreenUtils.Image cracks = CRACKS_1;
        if (elapsed > 1400)
        {
            stage = 4;
            stageStart = 1400;
            cracks = CRACKS_4;
        }
        else if (elapsed > 900)
        {
            stage = 3;
            stageStart = 900;
            cracks = CRACKS_3;
        }
        else if (elapsed > 400)
        {
            stage = 2;
            stageStart = 400;
            cracks = CRACKS_2;
        }

        //crystal cracks each stage, lower every time
        if (stage > playedStage)
        {
            playedStage = stage;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.1f - stage * 0.15f, 1f));

            //reality gives out on the last stage
            if (stage == 4)
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BEACON_DEACTIVATE, 0.6f, 1f));
        }

        //world goes dark as it falls apart
        ScreenUtils.fill(guiGraphics, 0, 0, width, height, FastColor.ARGB32.color((int) (progress * progress * 255), 0));

        //cracks stretched over the screen, shaking harder over time
        float shake = progress * 6;
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate((Math.random() - 0.5) * shake, (Math.random() - 0.5) * shake, 0);
        guiGraphics.pose().scale(width / 960f, height / 540f, 1);

        //chromatic aberration, splits wider over time
        float split = 1.5f + progress * 3.5f;

        //red copy
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(split, 0, 0);
        ScreenUtils.setColorF(0.35f, 1, 0.1f, 0.15f);
        cracks.render(guiGraphics);
        guiGraphics.pose().popPose();

        //cyan copy
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(-split, 0, 0);
        ScreenUtils.setColorF(0.35f, 0.1f, 0.9f, 1);
        cracks.render(guiGraphics);
        guiGraphics.pose().popPose();

        //cracks
        ScreenUtils.setColorF(0.95f, 1, 1, 1);
        cracks.render(guiGraphics);
        guiGraphics.pose().popPose();

        //flash when a stage breaks
        long sinceStage = elapsed - stageStart;
        if (sinceStage < 150)
            ScreenUtils.fill(guiGraphics, 0, 0, width, height, FastColor.ARGB32.color((int) ((1 - sinceStage / 150f) * 90), 0xFFFFFF));
    }

    //health reads 0 only while the hearts draw
    public static void hideHealth(LocalPlayer player)
    {
        if (System.currentTimeMillis() - start > 3000) return;

        healthHidden = true;
        hiddenHealth = player.getHealth();
        player.setHealth(0);
    }

    public static void shakeCamera(ViewportEvent.ComputeCameraAngles event)
    {
        long elapsed = System.currentTimeMillis() - start;
        if (elapsed > 3000) return;

        //camera trembles harder over time
        float shake = elapsed / 3000f * 3;
        event.setYaw(event.getYaw() + (float) (Math.random() - 0.5) * shake);
        event.setPitch(event.getPitch() + (float) (Math.random() - 0.5) * shake);
        event.setRoll(event.getRoll() + (float) (Math.random() - 0.5) * shake * 2);
    }
}
