package com.wdiscute.echoes.wisps;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public class WispFreedEvent extends PlayerEvent
{
    ResourceLocation wisp;
    int count;

    public WispFreedEvent(ServerPlayer player, ResourceLocation wisp, int count)
    {
        super(player);
        this.wisp = wisp;
        this.count = count;
    }

    public ResourceLocation getWisp()
    {
        return wisp;
    }

    //total wisps the player has freed, with this one
    public int getCount()
    {
        return count;
    }
}
