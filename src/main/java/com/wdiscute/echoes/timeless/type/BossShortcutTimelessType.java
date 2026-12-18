package com.wdiscute.echoes.timeless.type;

import com.mojang.serialization.MapCodec;
import com.wdiscute.echoes.entity.boss.sculkedtrader.SculkedTraderEntity;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECTimelessTypes;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class BossShortcutTimelessType extends AnomalyTimelessType
{
    public static final MapCodec<BossShortcutTimelessType> CODEC = MapCodec.unit(BossShortcutTimelessType::new);

    @Override
    public void onPlayerAdded(ServerPlayer player, TimelessInstance instance)
    {
        //display goal
        player.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("echoes.timeless.boss_shortcut.goal")));
    }

    @Override
    public void onPlayerDeath(ServerPlayer player, TimelessInstance instance)
    {
        turnIntoSpecter(player);
    }

    @Override
    public void onEntityKilled(ServerLevel sl, TimelessInstance instance, @Nullable Player killer, Entity killedEntity)
    {
        if (!(killedEntity instanceof SculkedTraderEntity)) return;

        MinecraftServer server = sl.getServer();
        List<ServerPlayer> players = instance.getPlayers(sl);
        ServerPlayer[] playerArray = players.toArray(ServerPlayer[]::new);
        markCompleted(instance, playerArray);

        //highest multiple of 5 reached by anyone inside
        int bestStage = 0;
        for (ServerPlayer player : players)
            bestStage = Math.max(bestStage, player.getData(ECDataAttachments.TIMELESS_DATA).maxStage());
        int targetDepth = bestStage / 5 * 5;

        TimelessInstance hub = instance.getHub(server);

        //no shortcut ahead, back to the parent level
        if (targetDepth <= getDepth() || hub == null || !(hub.type instanceof HubTimelessType hubType))
        {
            returnToParent(playerArray);
            instance.close(sl, new ArrayList<>());
            return;
        }

        TimelessInstance target = hubType.getOrCreateLevel(server, hub, targetDepth);

        for (ServerPlayer player : players)
        {
            if (player.isSpectator())
                player.setGameMode(GameType.SURVIVAL);

            target.addPlayer(player);
        }

        instance.close(sl, new ArrayList<>());
    }

    @Override
    public void tick(ServerLevel sl, TimelessInstance instance)
    {
        boolean everyoneDead = instance.getPlayers(sl).stream().allMatch(Player::isSpectator);

        //failed, out of the timeless
        if (everyoneDead)
        {
            exitTimeless(instance.getPlayers(sl).toArray(ServerPlayer[]::new));
            instance.close(sl, new ArrayList<>());
        }
    }

    @Override
    public MapCodec<? extends TimelessType> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<TimelessType, TimelessType> getRegistryHolder()
    {
        return ECTimelessTypes.BOSS_SHORTCUT;
    }
}
