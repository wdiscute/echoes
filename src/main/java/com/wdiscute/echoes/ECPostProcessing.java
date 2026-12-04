package com.wdiscute.echoes;

import com.wdiscute.echoes.entity.misc.portal.TimelessPortalEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ECPostProcessing implements LayeredDraw.Layer
{
    public static int MAX_FISHEYE = 100;
    public static int MAX_FISHEYE_DISTANCE = 7;
    public static int fishEye = 0;

    public static int MAX_CA = 10;
    public static int MAX_CA_DISTANCE = 10;
    public static int ca = 0;

    public static int MAX_CG = 64;
    public static int MAX_CG_DISTANCE = 10;
    public static int cg = 0;

    Vec3 cachedPos = Vec3.ZERO;

    @Override
    public void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker)
    {
        LocalPlayer player = Minecraft.getInstance().player;
        Level level = Minecraft.getInstance().level;
        if(player == null || level == null) return;

        if(cachedPos == player.position()) return;
        cachedPos = player.position();

        //pp disable config
        if(!ECConfig.ENABLE_PORTAL_POST_PROCESSING.get())
        {
            reset();
            return;
        }

        if(TimelessPortalEntity.portals.isEmpty())
        {
            reset();
            return;
        }

        BlockPos closest = TimelessPortalEntity.getClosestOpenPortal(player.blockPosition());

        //skip if there's no portal
        if(closest.equals(BlockPos.ZERO))
        {
            reset();
            return;
        }

        //if portal entity is gone or looting, remove it from pool
        if(level.getEntitiesOfClass(TimelessPortalEntity.class, new AABB(closest.above()), o -> o.getPortalPos().equals(closest) && !o.isLooting()).isEmpty())
        {
            TimelessPortalEntity.portals.remove(closest);
            return;
        }

        double distance = closest.getCenter().distanceTo(player.position());

        //guiGraphics.text(Minecraft.getInstance().font, "fisheye: " + fishEye, 100, 100, 0xffffffff, true);
        //guiGraphics.text(Minecraft.getInstance().font, "ca: " + ca, 100, 110, 0xffffffff, true);
        //guiGraphics.text(Minecraft.getInstance().font, "cg: " + ca, 100, 120, 0xffffffff, true);

        fishEye = (int) (MAX_FISHEYE * Math.max(0f, 1f - distance / MAX_FISHEYE_DISTANCE));
        ca = (int) (MAX_CA * Math.max(0f, 1f - distance / MAX_CA_DISTANCE));
        cg = (int) (MAX_CG * Math.max(0f, 1f - distance / MAX_CG_DISTANCE));
    }

    public static void reset()
    {
        fishEye = 0;
        ca = 0;
        cg = 0;
    }
}
