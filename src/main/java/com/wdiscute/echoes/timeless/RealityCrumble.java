package com.wdiscute.echoes.timeless;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.network.ECCBRealityCrumblePayload;
import com.wdiscute.echoes.registry.ECDataAttachments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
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

        //held in place when falling into the void
        if (player.getY() < sl.getMinBuildHeight())
        {
            player.setNoGravity(true);
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
        }

        //overlay for the player and the spectators
        for (ServerPlayer sp : instance.getPlayers(sl))
            PacketDistributor.sendToPlayer(sp, new ECCBRealityCrumblePayload());
    }

    public static void tick(ServerPlayer player)
    {
        int ticks = player.getData(ECDataAttachments.CRUMBLING) - 1;
        player.setData(ECDataAttachments.CRUMBLING, ticks);

        if (ticks > 0) return;

        //health and gravity back once it's over
        player.setHealth(5);
        player.setNoGravity(false);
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
