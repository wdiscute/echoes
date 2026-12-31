package com.wdiscute.echoes.wisps;

import com.wdiscute.echoes.registry.ECDataAttachments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;

public class WispAPI
{
    //ids of every wisp the player freed
    public static List<ResourceLocation> getWisps(Player player)
    {
        return player.getData(ECDataAttachments.WISPS);
    }

    public static int getCount(Player player)
    {
        return getWisps(player).size();
    }

    public static boolean has(Player player, ResourceLocation wisp)
    {
        return getWisps(player).contains(wisp);
    }

    //returns false if the player already had it
    public static boolean add(ServerPlayer player, ResourceLocation wisp)
    {
        if (has(player, wisp)) return false;

        List<ResourceLocation> wisps = new ArrayList<>(getWisps(player));
        wisps.add(wisp);
        player.setData(ECDataAttachments.WISPS, wisps);

        //level builder playtests don't count
        if (!player.hasData(ECDataAttachments.PLAYTEST_RETURN))
            NeoForge.EVENT_BUS.post(new WispFreedEvent(player, wisp, wisps.size()));

        return true;
    }

    //returns false if the player didn't have it
    public static boolean remove(ServerPlayer player, ResourceLocation wisp)
    {
        if (!has(player, wisp)) return false;

        List<ResourceLocation> wisps = new ArrayList<>(getWisps(player));
        wisps.remove(wisp);
        player.setData(ECDataAttachments.WISPS, wisps);
        return true;
    }

    public static void reset(ServerPlayer player)
    {
        player.setData(ECDataAttachments.WISPS, List.of());
    }
}
