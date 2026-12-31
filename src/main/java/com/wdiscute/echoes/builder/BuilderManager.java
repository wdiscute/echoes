package com.wdiscute.echoes.builder;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.blocks.marker.TimelessMarkerBlock;
import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.type.TimelessType;
import com.wdiscute.utils.ValueHelper;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.LongStream;

public class BuilderManager extends SavedData
{
    public final List<BuilderLevel> levels;

    //only ever goes up so slots are never reused
    public int nextSlot;

    //non saved
    //prisma blocks changed this tick and what they were before
    public Long2ObjectOpenHashMap<BlockState> changes = new Long2ObjectOpenHashMap<>();
    //whole levels being placed, nothing is mirrored
    public boolean paused = false;
    //inside the tick of the builder dimension
    public boolean ticking = false;

    public BuilderManager()
    {
        this(List.of(), 0);
    }

    public BuilderManager(List<BuilderLevel> levels, int nextSlot)
    {
        this.levels = new ArrayList<>(levels);
        this.nextSlot = nextSlot;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries)
    {
        ValueHelper.store("levels", BuilderLevel.CODEC.listOf(), levels, tag);
        ValueHelper.store("next_slot", Codec.INT, nextSlot, tag);
        return tag;
    }

    public static BuilderManager load(CompoundTag tag, HolderLookup.Provider registries)
    {
        //levels deleted before the game restarted are gone
        List<BuilderLevel> levels = new ArrayList<>(ValueHelper.read("levels", BuilderLevel.CODEC.listOf(), tag).orElse(List.of()));
        levels.removeIf(o -> o.deletedIn.isPresent() && !o.deletedIn.get().equals(BuilderLevel.SESSION));

        return new BuilderManager(
                levels,
                ValueHelper.read("next_slot", Codec.INT, tag).orElse(0));
    }

    public static BuilderManager get(MinecraftServer server)
    {
        return server.getLevel(Echoes.BUILDER).getDataStorage().computeIfAbsent(new Factory<>(BuilderManager::new, BuilderManager::load), "level_builder");
    }

    public @Nullable BuilderLevel getLevel(UUID uuid)
    {
        for (BuilderLevel level : levels)
            if (level.uuid.equals(uuid)) return level;

        return null;
    }

    public @Nullable BuilderLevel getAt(BlockPos bp)
    {
        for (BuilderLevel level : levels)
            if (level.isInSlot(bp)) return level;

        return null;
    }

    public BuilderLevel create(String name, String author, TimelessType type)
    {
        BuilderLevel level = new BuilderLevel(UUID.randomUUID(), nextSlot, name, author, type, 1, false, true, Map.of(), LongStream.empty(), Optional.empty(), 0, 0, Optional.empty(), 10, BuilderLevel.getDefaultRestrictions());
        nextSlot++;
        levels.add(level);
        setDirty();
        return level;
    }

    //moves a level to the place of another one
    public void move(UUID uuid, String target)
    {
        BuilderLevel level = getLevel(uuid);
        if (level == null) return;

        for (int i = 0; i < levels.size(); i++)
        {
            if (levels.get(i).uuid.toString().equals(target))
            {
                levels.remove(level);
                levels.add(i, level);
                setDirty();
                return;
            }
        }
    }

    //called for every block that changes in the builder dimension
    public static void onBlockChanged(ServerLevel sl, BlockPos bp, BlockState oldState, BlockState newState)
    {
        BuilderManager manager = get(sl.getServer());
        BuilderLevel level = manager.getAt(bp);
        if (level == null) return;

        level.addChunk(bp);
        manager.setDirty();

        if (BuilderLevel.isPrismaSide(bp))
        {
            countMarker(level, oldState, -1);
            countMarker(level, newState, 1);
        }

        //edits by players, grass growing doesn't count
        if (!manager.ticking)
        {
            level.changed = true;
            level.beaten = false;
        }

        if (manager.paused) return;

        //keep the oldest state of the tick
        if (BuilderLevel.isPrismaSide(bp))
            manager.changes.putIfAbsent(bp.asLong(), oldState);
    }

    private static void countMarker(BuilderLevel level, BlockState state, int amount)
    {
        if (!state.is(ECBlocks.TIMELESS_MARKER)) return;

        switch (state.getValue(TimelessMarkerBlock.TYPE))
        {
            case GROUND_MELEE_ENEMY, GROUND_RANGED_ENEMY, FLYING_ENEMY -> level.enemies += amount;
            case CHEST -> level.chests += amount;
        }
    }

    public static void setBeaten(ServerPlayer player, TimelessInstance instance)
    {
        if (instance.builderLevel == null) return;

        BuilderManager manager = get(player.getServer());
        BuilderLevel level = manager.getLevel(instance.builderLevel);
        if (level == null) return;
        if (level.changed) return;

        level.beaten = true;
        manager.setDirty();
        player.sendSystemMessage(Component.translatable("echoes.level_builder.beaten", level.name));
    }
}
