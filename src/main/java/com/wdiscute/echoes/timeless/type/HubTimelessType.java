package com.wdiscute.echoes.timeless.type;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.wdiscute.echoes.registry.ECTimelessTypes;
import com.wdiscute.echoes.timeless.TimelessData;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.TimelessManager;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.*;

public class HubTimelessType extends TimelessType
{
    public static final MapCodec<HubTimelessType> CODEC = MapCodec.unit(HubTimelessType::new);

    private static final Codec<List<Utils.Duo<Integer, UUID>>> LEVELS_CODEC =
            Utils.Duo.codec(Codec.INT, "depth", UUIDUtil.CODEC, "instance").listOf();

    private static final Codec<List<Utils.Duo<UUID, ResourceLocation>>> ANOMALIES_CODEC =
            Utils.Duo.codec(UUIDUtil.CODEC, "instance", ResourceLocation.CODEC, "level").listOf();

    //levels of the run by depth
    public final Map<Integer, UUID> levels = new HashMap<>();

    //anomalies of the run and their level id
    public final List<Utils.Duo<UUID, ResourceLocation>> anomalies = new ArrayList<>();

    //depth the hub portal leads to
    public int startDepth = 1;

    //portal the run started from
    public BlockPos portalPos = BlockPos.ZERO;
    public ResourceLocation portalDimension = Level.OVERWORLD.location();

    //run starts in the tutorial, picked from the first player in
    public boolean tutorial = false;

    @Override
    public boolean isAnomaly()
    {
        return false;
    }

    @Override
    public void onLoad(ServerLevel sl, TimelessInstance instance, ServerPlayer player)
    {
        startDepth = Math.max(1, TimelessData.get(player).maxStage());
        instance.phase = TimelessInstance.Phase.FINISHED;
    }

    @Override
    public void onPlayerDeath(ServerPlayer player, TimelessInstance instance)
    {
        exitTimeless(player);
    }

    @Override
    public void onPortalUsed(ServerLevel sl, TimelessInstance instance, ServerPlayer player)
    {
        TimelessInstance level = getOrCreateLevel(sl.getServer(), instance, startDepth);
        level.addPlayer(player);
    }

    @Override
    public void attemptClose(ServerLevel sl, TimelessInstance instance)
    {
        //keep the run open while anyone in it is alive
        if (isAlive(sl, instance)) return;

        if (instance.grace > 0)
        {
            instance.grace--;
            return;
        }

        closeRun(sl, instance);
    }

    //true while anyone in the run is alive
    public boolean isAlive(ServerLevel sl, TimelessInstance hub)
    {
        for (TimelessInstance runInstance : getRunInstances(sl.getServer(), hub))
            if (runInstance.getPlayers(sl).stream().anyMatch(o -> !o.isSpectator()))
                return true;

        return false;
    }

    //closes every instance of the run
    public void closeRun(ServerLevel sl, TimelessInstance hub)
    {
        List<MaybeStack> timelessLoot = new ArrayList<>();
        for (TimelessInstance runInstance : getRunInstances(sl.getServer(), hub))
            runInstance.close(sl, timelessLoot);

        hub.giveLoot(sl.getServer(), timelessLoot);
    }

    public TimelessInstance getOrCreateLevel(MinecraftServer server, TimelessInstance hub, int depth)
    {
        if (levels.containsKey(depth))
        {
            TimelessInstance existing = TimelessManager.getOrNull(server, levels.get(depth));
            if (existing != null)
                return existing;
        }

        TimelessInstance level = TimelessManager.getOrCreate(server, UUID.randomUUID());
        if (level.type instanceof DefaultTimelessType levelType)
            levelType.depth = depth;
        level.type.hubInstance = hub.uuid;
        levels.put(depth, level.uuid);
        return level;
    }

    public boolean hasAnomaly(UUID anomaly)
    {
        return anomalies.stream().anyMatch(o -> o.first().equals(anomaly));
    }

    //hub, levels and anomalies of the run that are still open
    public List<TimelessInstance> getRunInstances(MinecraftServer server, TimelessInstance hub)
    {
        List<TimelessInstance> run = new ArrayList<>();
        run.add(hub);

        for (UUID uuid : levels.values())
        {
            TimelessInstance level = TimelessManager.getOrNull(server, uuid);
            if (level != null)
                run.add(level);
        }

        for (Utils.Duo<UUID, ResourceLocation> anomaly : anomalies)
        {
            TimelessInstance anomalyInstance = TimelessManager.getOrNull(server, anomaly.first());
            if (anomalyInstance != null)
                run.add(anomalyInstance);
        }

        return run;
    }

    @Override
    public void saveAdditional(CompoundTag tag)
    {
        List<Utils.Duo<Integer, UUID>> levelList = levels.entrySet()
                .stream()
                .map(o -> new Utils.Duo<>(o.getKey(), o.getValue()))
                .toList();

        ValueHelper.store("levels", LEVELS_CODEC, levelList, tag);
        ValueHelper.store("anomalies", ANOMALIES_CODEC, anomalies, tag);
        ValueHelper.store("start_depth", Codec.INT, startDepth, tag);
        ValueHelper.store("portal_pos", BlockPos.CODEC, portalPos, tag);
        ValueHelper.store("portal_dim", ResourceLocation.CODEC, portalDimension, tag);
        ValueHelper.store("tutorial", Codec.BOOL, tutorial, tag);
    }

    @Override
    public void loadAdditional(CompoundTag tag)
    {
        ValueHelper.read("levels", LEVELS_CODEC, tag).orElse(List.of()).forEach(o -> levels.put(o.first(), o.second()));
        anomalies.addAll(ValueHelper.read("anomalies", ANOMALIES_CODEC, tag).orElse(List.of()));
        startDepth = ValueHelper.read("start_depth", Codec.INT, tag).orElse(1);
        portalPos = ValueHelper.read("portal_pos", BlockPos.CODEC, tag).orElse(BlockPos.ZERO);
        portalDimension = ValueHelper.read("portal_dim", ResourceLocation.CODEC, tag).orElse(Level.OVERWORLD.location());
        tutorial = ValueHelper.read("tutorial", Codec.BOOL, tag).orElse(false);
    }

    @Override
    public boolean isBuildable()
    {
        return false;
    }

    @Override
    public MapCodec<? extends TimelessType> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<TimelessType, TimelessType> getRegistryHolder()
    {
        return ECTimelessTypes.HUB;
    }
}
