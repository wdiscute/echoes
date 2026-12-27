package com.wdiscute.echoes.timeless.type;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.blocks.marker.TimelessMarkerBlock;
import com.wdiscute.echoes.builder.BuilderField;
import com.wdiscute.echoes.builder.BuilderReport;
import com.wdiscute.echoes.entity.boss.sculkedtrader.SculkedTraderEntity;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECTimelessTypes;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.nbt.CompoundTag;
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

public class BossShortcutTimelessType extends AnomalyTimelessType implements TimedTimelessType
{
    public static final MapCodec<BossShortcutTimelessType> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.INT.optionalFieldOf("duration_ticks", 6000).forGetter(o -> o.durationTicks)
            ).apply(instance, BossShortcutTimelessType::new));

    private final int durationTicks;

    public long timeToExit = Long.MAX_VALUE;

    public BossShortcutTimelessType()
    {
        this(6000);
    }

    public BossShortcutTimelessType(int durationTicks)
    {
        this.durationTicks = durationTicks;
    }

    @Override
    public long getTimeToExit()
    {
        return timeToExit;
    }

    @Override
    public void setTimeToExit(long timeToExit)
    {
        this.timeToExit = timeToExit;
    }

    @Override
    public void onLoad(ServerLevel sl, TimelessInstance instance, ServerPlayer player)
    {
        timeToExit = sl.getGameTime() + durationTicks;
    }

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
        boolean timeUp = sl.getGameTime() > timeToExit;
        boolean everyoneDead = instance.getPlayers(sl).stream().allMatch(Player::isSpectator);

        //failed, out of the timeless
        if (timeUp || everyoneDead)
        {
            exitTimeless(instance.getPlayers(sl).toArray(ServerPlayer[]::new));
            instance.close(sl, new ArrayList<>());
        }
    }

    @Override
    public void saveAdditional(CompoundTag tag)
    {
        super.saveAdditional(tag);
        ValueHelper.store("time_to_exit", Codec.LONG, timeToExit, tag);
    }

    @Override
    public void loadAdditional(CompoundTag tag)
    {
        super.loadAdditional(tag);
        timeToExit = ValueHelper.read("time_to_exit", Codec.LONG, tag).orElse(Long.MAX_VALUE);
    }

    @Override
    public List<BuilderField<TimelessType>> getBuilderFields()
    {
        return List.of(BuilderField.number("echoes.level_builder.seconds_label", durationTicks / 20, 1, 3600, o -> new BossShortcutTimelessType(o * 20)));
    }

    @Override
    public void checkLevel(BuilderReport report)
    {
        report.checkSingle(TimelessMarkerBlock.Type.BOSS);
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
