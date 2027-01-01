package com.wdiscute.echoes.compat.jade;

import com.wdiscute.echoes.TimelessGUILayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import snownee.jade.api.Accessor;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.ui.IBoxElement;
import snownee.jade.api.ui.TooltipRect;

@WailaPlugin
public class ECJadePlugin implements IWailaPlugin
{
    @Override
    public void registerClient(IWailaClientRegistration registration)
    {
        registration.addBeforeRenderCallback(ECJadePlugin::moveBelowBossBar);
    }

    //true hides the tooltip
    private static boolean moveBelowBossBar(IBoxElement box, TooltipRect tooltip, GuiGraphics guiGraphics, Accessor<?> accessor)
    {
        if (TimelessGUILayer.bossBarBottom == 0) return false;

        int middleX = Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2;
        Rect2i rect = tooltip.rect;

        //beside the bar
        if (rect.getX() > middleX + 142) return false;
        if (rect.getX() + rect.getWidth() < middleX - 142) return false;

        //wide tooltips also go below the timer and enraged text
        int y = TimelessGUILayer.bossBarBottom;
        if (rect.getX() < middleX - 95)
            y += 20;

        if (rect.getY() < y)
            rect.setY(y);
        return false;
    }
}
