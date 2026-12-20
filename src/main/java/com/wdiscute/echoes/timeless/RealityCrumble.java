package com.wdiscute.echoes.timeless;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.network.ECCBRealityCrumblePayload;
import com.wdiscute.echoes.registry.ECDataAttachments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public class RealityCrumble
{
    public static boolean isLastAlive(ServerLevel sl, TimelessInstance instance, ServerPlayer player)
    {
        return instance.getPlayers(sl).stream().noneMatch(o -> o != player && !o.isSpectator());
    }

    //keeps the player alive for 3 seconds while everyone's screen falls apart
    public static void start(ServerLevel sl, TimelessInstance instance, ServerPlayer player)
    {
        player.setData(ECDataAttachments.CRUMBLING, 60);
        player.setHealth(0.01f);

        //overlay for the player and the spectators
        for (ServerPlayer sp : instance.getPlayers(sl))
            PacketDistributor.sendToPlayer(sp, new ECCBRealityCrumblePayload());
    }

    public static void tick(ServerPlayer player)
    {
        int ticks = player.getData(ECDataAttachments.CRUMBLING) - 1;
        player.setData(ECDataAttachments.CRUMBLING, ticks);

        //no floating kick while kept alive in the air
        TimelessInstance.resetFloating(player);

        if (ticks > 0) return;

        //health back once it's over
        player.setHealth(10);
        player.fallDistance = 0;

        if (!player.level().dimension().equals(Echoes.TIMELESS)) return;

        //the death goes through
        TimelessInstance closest = TimelessManager.getClosest(player.getServer(), player.blockPosition());
        if (closest == null) return;

        closest.type.onPlayerDeath(player, closest);

        //last one alive, close without waiting for grace
        closest.closeIfNobodyAlive(player.serverLevel());
    }
}
