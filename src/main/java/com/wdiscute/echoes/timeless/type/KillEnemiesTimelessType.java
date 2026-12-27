package com.wdiscute.echoes.timeless.type;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.builder.BuilderField;
import com.wdiscute.echoes.builder.BuilderReport;
import com.wdiscute.echoes.registry.ECTimelessTypes;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class KillEnemiesTimelessType extends AnomalyTimelessType implements TimedTimelessType
{
    public static final MapCodec<KillEnemiesTimelessType> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.INT.fieldOf("kills").forGetter(o -> o.killsNeeded),
                    Codec.INT.fieldOf("duration_ticks").forGetter(o -> o.durationTicks)
            ).apply(instance, KillEnemiesTimelessType::new));

    private final int killsNeeded;
    private final int durationTicks;

    public int kills = 0;
    public long timeToExit = Long.MAX_VALUE;

    public KillEnemiesTimelessType()
    {
        this(10, 600);
    }

    public KillEnemiesTimelessType(int killsNeeded, int durationTicks)
    {
        this.killsNeeded = killsNeeded;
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
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("echoes.timeless.kill_enemies.goal", killsNeeded)));
    }

    @Override
    public void onPlayerDeath(ServerPlayer player, TimelessInstance instance)
    {
        turnIntoSpecter(player);
    }

    @Override
    public void onEntityKilled(ServerLevel sl, TimelessInstance instance, @Nullable Player killer, Entity killedEntity)
    {
        if (!(killedEntity instanceof Mob)) return;

        kills++;

        //display progress
        for (ServerPlayer player : instance.getPlayers(sl))
            player.displayClientMessage(Component.translatable("echoes.timeless.kill_enemies.progress", kills, killsNeeded), true);

        //goal reached, back to the parent level
        if (kills >= killsNeeded)
        {
            ServerPlayer[] players = instance.getPlayers(sl).toArray(ServerPlayer[]::new);
            markCompleted(instance, players);
            returnToParent(players);
            instance.close(sl, new ArrayList<>());
        }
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
        ValueHelper.store("kills", Codec.INT, kills, tag);
        ValueHelper.store("time_to_exit", Codec.LONG, timeToExit, tag);
    }

    @Override
    public void loadAdditional(CompoundTag tag)
    {
        super.loadAdditional(tag);
        kills = ValueHelper.read("kills", Codec.INT, tag).orElse(0);
        timeToExit = ValueHelper.read("time_to_exit", Codec.LONG, tag).orElse(Long.MAX_VALUE);
    }

    @Override
    public List<BuilderField<TimelessType>> getBuilderFields()
    {
        return List.of(
                BuilderField.number("echoes.level_builder.kills_label", killsNeeded, 1, 999, o -> new KillEnemiesTimelessType(o, durationTicks)),
                BuilderField.number("echoes.level_builder.seconds_label", durationTicks / 20, 1, 3600, o -> new KillEnemiesTimelessType(killsNeeded, o * 20)));
    }

    @Override
    public void checkLevel(BuilderReport report)
    {
        if (report.getEnemies() < killsNeeded)
            report.warn("few_enemies", null, killsNeeded, report.getEnemies());
    }

    @Override
    public MapCodec<? extends TimelessType> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<TimelessType, TimelessType> getRegistryHolder()
    {
        return ECTimelessTypes.KILL_ENEMIES;
    }
}
