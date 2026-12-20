package com.wdiscute.echoes.timeless;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.*;

public class TimelessManager extends SavedData
{
    public static final Codec<TimelessManager> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            TimelessInstance.CODEC.listOf().fieldOf("instances").forGetter(sd -> sd.instances.stream().toList()),
            Codec.INT.optionalFieldOf("next_slot", 0).forGetter(sd -> sd.nextSlot)
    ).apply(instance, TimelessManager::new));

    public static final String NAME = "timeless_instances";

    //distance between each instance origin, must stay above 2000 because of the 1000 block radius checks around origin
    public static final int SLOT_SPACING = 2048;

    @Override
    public CompoundTag save(CompoundTag compoundTag, HolderLookup.Provider registries)
    {
        ValueHelper.store("instances", TimelessInstance.CODEC.listOf(), instances.stream().toList(), compoundTag);
        ValueHelper.store("next_slot", Codec.INT, nextSlot, compoundTag);
        return compoundTag;
    }

    public static TimelessManager load(CompoundTag compoundTag, HolderLookup.Provider registries)
    {
        return new TimelessManager(
                ValueHelper.read("instances", TimelessInstance.CODEC.listOf(), compoundTag).orElse(List.of()),
                ValueHelper.read("next_slot", Codec.INT, compoundTag).orElse(0));
    }

    public final Set<TimelessInstance> instances;

    //index of the next spiral slot, only ever goes up so slots are never reused
    public int nextSlot;

    public TimelessManager()
    {
        instances = new HashSet<>();
        nextSlot = 0;
    }

    public TimelessManager(List<TimelessInstance> instances, int nextSlot)
    {
        this.instances = new HashSet<>(instances);
        this.nextSlot = nextSlot;
    }

    public static Factory<TimelessManager> factory()
    {
        return new Factory<>(TimelessManager::new, TimelessManager::load);
    }

    public static TimelessManager getSavedData(MinecraftServer server)
    {
        return server.getLevel(Echoes.TIMELESS).getDataStorage().computeIfAbsent(factory(), NAME);
    }

    public static TimelessInstance getClosest(MinecraftServer server, BlockPos pos)
    {
        return getClosest(server, pos, Integer.MAX_VALUE);
    }

    public static TimelessInstance getClosest(MinecraftServer server, BlockPos pos, int range)
    {
        TimelessInstance instanceToReturn = null;
        int shortestDistanceFound = Integer.MAX_VALUE;

        for (TimelessInstance instance : getSavedData(server).instances)
        {
            int currentDist = Math.abs(instance.origin.getX() - pos.getX()) +
                              Math.abs(instance.origin.getY() - pos.getY()) +
                              Math.abs(instance.origin.getZ() - pos.getZ());

            if (currentDist < shortestDistanceFound && currentDist < range)
            {
                shortestDistanceFound = currentDist;
                instanceToReturn = instance;
            }
        }

        return instanceToReturn;
    }

    //instance whose slot holds the position
    public static @Nullable TimelessInstance getAt(MinecraftServer server, BlockPos pos)
    {
        for (TimelessInstance instance : getSavedData(server).instances)
            if (instance.isInSlot(pos)) return instance;

        return null;
    }

    public static TimelessInstance getOrCreate(MinecraftServer server, UUID instanceUUID)
    {
        TimelessManager savedData = getSavedData(server);
        return savedData.getOrCreate(instanceUUID);
    }

    public static void remove(MinecraftServer server, UUID instanceToRemove)
    {
        getSavedData(server).instances.removeIf(o -> o.uuid.equals(instanceToRemove));
    }

    public static @Nullable TimelessInstance getOrNull(MinecraftServer server, UUID instanceUUID)
    {
        TimelessManager savedData = getSavedData(server);
        return savedData.getOrNull(instanceUUID);
    }

    public @Nullable TimelessInstance getOrNull(UUID instanceUUID)
    {
        for (TimelessInstance instance : instances)
        {
            if (instance.uuid.equals(instanceUUID))
                return instance;
        }

        return null;
    }

    public TimelessInstance getOrCreate(UUID instanceUUID)
    {
        for (TimelessInstance instance : instances)
        {
            if (instance.uuid.equals(instanceUUID))
                return instance;
        }

        TimelessInstance timelessInstance = TimelessInstance.create(instanceUUID, getSlotOrigin(nextSlot));
        nextSlot++;
        instances.add(timelessInstance);
        setDirty();
        return timelessInstance;
    }

    //square spiral around 0 0, slot 0 is the center, then each ring k goes around it with 8k slots
    public static BlockPos getSlotOrigin(int slot)
    {
        if (slot <= 0)
            return new BlockPos(0, -50, 0);

        int ring = (int) Math.ceil((Math.sqrt(slot + 1) - 1) / 2);
        int side = 2 * ring;
        int last = (side + 1) * (side + 1) - 1;

        int x;
        int z;

        if (slot >= last - side)
        {
            //bottom edge
            x = ring - (last - slot);
            z = -ring;
        }
        else if (slot >= last - side * 2)
        {
            //left edge
            x = -ring;
            z = -ring + (last - side - slot);
        }
        else if (slot >= last - side * 3)
        {
            //top edge
            x = -ring + (last - side * 2 - slot);
            z = ring;
        }
        else
        {
            //right edge
            x = ring;
            z = ring - (last - side * 3 - slot);
        }

        return new BlockPos(x * SLOT_SPACING, -50, z * SLOT_SPACING);
    }

    public void tick(ServerLevel sl)
    {
        sl.setRainLevel(sl.getRainLevel(0) - 0.01f);

        //attempt close instance, only while someone is online
        if (sl.getServer().getPlayerCount() > 0)
            instances.forEach(o -> o.attemptClose(sl));

        instances.stream().filter(o -> o.shouldTick(sl)).forEach(o -> o.tick(sl));

        instances.removeIf(o -> o.phase.equals(TimelessInstance.Phase.CLOSED));

        this.setDirty();
    }
}
