package com.wdiscute.echoes.timeless.type;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.builder.BuilderField;
import com.wdiscute.echoes.builder.BuilderManager;
import com.wdiscute.echoes.builder.BuilderReport;
import com.wdiscute.echoes.entity.misc.specter.SpecterEntity;
import com.wdiscute.echoes.registry.ECEntities;
import com.wdiscute.echoes.timeless.TimelessData;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.TimelessManager;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.ValueHelper;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public abstract class TimelessType
{
    //hub of the run this instance belongs to, random when not part of a run
    public UUID hubInstance = UUID.randomUUID();

    public static final Codec<TimelessType> CODEC = ResourceLocation.CODEC
            .dispatch(o -> o.getRegistryHolderOrThrow().getId(),
                    loc ->
                    {
                        if (!Echoes.TIMELESS_TYPE_REGISTRY.containsKey(loc))
                            Echoes.LOGGER.error("Timeless type {} is not registered! " +
                                                "Make sure it's not dependent on another mod, and that you spelt the name correctly. " +
                                                "Using echoes:default instead.", loc);

                        return Echoes.TIMELESS_TYPE_REGISTRY.get(loc).codec();
                    });

    public static final StreamCodec<ByteBuf, TimelessType> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public abstract MapCodec<? extends TimelessType> codec();

    public abstract DeferredHolder<TimelessType, TimelessType> getRegistryHolder();

    public abstract boolean isAnomaly();

    public DeferredHolder<TimelessType, TimelessType> getRegistryHolderOrThrow()
    {
        if (getRegistryHolder() == null)
            throw new IllegalStateException("Timeless type " + this + " does not have a registry holder!");
        return getRegistryHolder();
    }

    public ResourceLocation getId()
    {
        return getRegistryHolderOrThrow().getId();
    }

    public Component getName()
    {
        return Component.translatable(getId().toLanguageKey("timeless_type"));
    }

    public Component getInfo()
    {
        return Component.translatable(getId().toLanguageKey("timeless_type", "info"));
    }

    //if levels of this type can be made in the level builder
    public boolean isBuildable()
    {
        return true;
    }

    //fields the level builder shows for this type
    public List<BuilderField<TimelessType>> getBuilderFields()
    {
        return List.of();
    }

    //adds what's missing in a level of this type to the level builder checks
    public void checkLevel(BuilderReport report)
    {
    }

    public static List<TimelessType> getBuildableTypes()
    {
        return Echoes.TIMELESS_TYPE_REGISTRY.stream().filter(TimelessType::isBuildable).toList();
    }

    //fresh copy with the same params
    public TimelessType copy()
    {
        return CODEC.encodeStart(NbtOps.INSTANCE, this).flatMap(o -> CODEC.parse(NbtOps.INSTANCE, o)).getOrThrow();
    }

    //depth used by restrictions and enemy scaling
    public int getDepth()
    {
        return 0;
    }

    public void onLoad(ServerLevel sl, TimelessInstance instance, ServerPlayer player)
    {
    }

    public void tick(ServerLevel sl, TimelessInstance instance)
    {
    }

    public void onPlayerAdded(ServerPlayer player, TimelessInstance instance)
    {
    }

    public void onPlayerRemoved(ServerPlayer player, TimelessInstance instance)
    {
    }

    public void onPlayerDeath(ServerPlayer player, TimelessInstance instance)
    {
    }

    public void onEntityKilled(ServerLevel sl, TimelessInstance instance, @Nullable Player killer, Entity killedEntity)
    {
    }

    public void attemptClose(ServerLevel sl, TimelessInstance instance)
    {
    }

    public void onPortalUsed(ServerLevel sl, TimelessInstance instance, ServerPlayer player)
    {
    }

    public final CompoundTag save()
    {
        CompoundTag tag = new CompoundTag();
        ValueHelper.store("hub_instance", UUIDUtil.CODEC, hubInstance, tag);
        saveAdditional(tag);
        return tag;
    }

    public final void load(CompoundTag tag)
    {
        hubInstance = ValueHelper.read("hub_instance", UUIDUtil.CODEC, tag).orElseGet(UUID::randomUUID);
        loadAdditional(tag);
    }

    public void saveAdditional(CompoundTag tag)
    {
    }

    public void loadAdditional(CompoundTag tag)
    {
    }

    //sends players back to the parent level next to the anomaly portal, specters are revived
    public static void returnToParent(ServerPlayer... players)
    {
        for (ServerPlayer player : players)
        {
            if (!player.level().dimension().equals(Echoes.TIMELESS))
                continue;

            ServerLevel sl = player.serverLevel();
            TimelessInstance instance = TimelessManager.getClosest(sl.getServer(), player.blockPosition());
            if (instance == null)
                continue;
            if (!(instance.type instanceof AnomalyTimelessType anomalyType))
                continue;
            if (anomalyType.parentInstance == null)
                continue;

            TimelessInstance parent = TimelessManager.getOrNull(sl.getServer(), anomalyType.parentInstance);

            //parent is gone, leave the timeless
            if (parent == null)
            {
                exitTimeless(player);
                continue;
            }

            if (player.isSpectator())
                player.setGameMode(GameType.SURVIVAL);

            parent.syncTime(player);
            BlockPos returnPos = anomalyType.returnPos;
            player.teleportTo(sl, returnPos.getX() + 0.5, returnPos.getY(), returnPos.getZ() + 0.5,
                    Set.of(), player.getYRot(), player.getXRot());
        }
    }

    //sends players to the overworld, their timeless loot comes out of the portal they entered from
    public static void exitTimeless(ServerPlayer... players)
    {
        for (ServerPlayer player : players)
        {
            if (!player.level().dimension().equals(Echoes.TIMELESS))
                continue;

            TimelessInstance instance = TimelessManager.getClosest(player.getServer(), player.blockPosition());
            if (instance == null)
                continue;

            List<MaybeStack> timelessLoot = new ArrayList<>();
            instance.removePlayer(player, timelessLoot);

            if (!timelessLoot.isEmpty())
                instance.giveLoot(player.getServer(), timelessLoot);
        }
    }

    //adds the instance's level to each player's completed levels
    public static void markCompleted(TimelessInstance instance, ServerPlayer... players)
    {
        for (ServerPlayer player : players)
        {
            if (instance.builderLevel != null)
                BuilderManager.setBeaten(player, instance);
            else
                TimelessData.increaseStageCount(player, instance.timelessLevel.id());
        }
    }

    //turns the player into a spectator with a specter where they died
    public static void turnIntoSpecter(ServerPlayer player)
    {
        ServerLevel sl = player.serverLevel();

        if (player.getY() < -64)
            player.teleportTo(player.getX(), -64, player.getZ());

        SpecterEntity specter = ECEntities.SPECTER.get().spawn(sl, player.blockPosition(), MobSpawnType.TRIGGERED);
        specter.setPlayer(player);
        specter.setPos(player.position());
        player.setGameMode(GameType.SPECTATOR);
    }
}
