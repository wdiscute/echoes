package com.wdiscute.echoes.timeless;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.ECTags;
import com.wdiscute.echoes.SculkAura;
import com.wdiscute.echoes.registry.ECParticles;
import com.wdiscute.echoes.timeless.type.HubTimelessType;
import com.wdiscute.utils.Utils;
import com.wdiscute.utils.ValueHelper;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntArrays;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

public class SculkAuraProcessor
{
    public record Aura(long center, int radius)
    {
    }

    public record Ring(BlockPos center, float radius, float increase)
    {
    }

    //saved, the sculk layer of every block that has one
    public final Long2ObjectOpenHashMap<BlockState> storedStates = new Long2ObjectOpenHashMap<>();
    public final Long2ObjectOpenHashMap<CompoundTag> storedTags = new Long2ObjectOpenHashMap<>();
    public final LongOpenHashSet flipped = new LongOpenHashSet();

    //non saved
    public final Set<Entity> sources = new HashSet<>();
    public float heartAuraBoost = 0;

    List<Aura> submitted = new ArrayList<>();
    List<Aura> applied = new ArrayList<>();
    List<Ring> rings = new ArrayList<>();
    Long2IntOpenHashMap coverage = new Long2IntOpenHashMap();
    LongArrayList wave = new LongArrayList();
    Long2IntOpenHashMap storedSections = new Long2IntOpenHashMap();
    Long2BooleanOpenHashMap emptySections = new Long2BooleanOpenHashMap();
    boolean synced = false;

    public void tick(ServerLevel sl, TimelessInstance instance)
    {
        emptySections.clear();

        //do not process auras in hub
        if (instance.type instanceof HubTimelessType)
        {
            sources.removeIf(Entity::isRemoved);
            return;
        }

        //submit auras from entities
        Iterator<Entity> iterator = sources.iterator();
        while (iterator.hasNext())
        {
            Entity entity = iterator.next();

            //removed or unloaded
            if (entity.isRemoved())
            {
                iterator.remove();
                continue;
            }

            //moved to another instance
            if (!instance.isInSlot(entity.blockPosition()))
            {
                iterator.remove();
                TimelessInstance other = TimelessManager.getAt(sl.getServer(), entity.blockPosition());
                if (other != null)
                    other.aura.sources.add(entity);
                continue;
            }

            //grows and shrinks with the closing sequence
            float radius = ((SculkAura) entity).getSculkAura() + heartAuraBoost;
            submitAura(sl, entity.position(), radius);
        }

        applyAuras(sl);
        processRings(sl);
    }

    //adds an aura for this tick, submit it every tick to keep it
    public void submitAura(ServerLevel sl, Vec3 pos, float radius)
    {
        if (radius <= 0) return;

        //particles
        float size = radius / 3;
        if ((int) size > 0)
            sl.sendParticles(ECParticles.SCULK.get(), pos.x, pos.y, pos.z, (int) size, size, size, size, 0);

        //radius in quarter blocks
        int quarters = Math.min(Math.round(radius * 4), MAX_QUARTERS);
        ensureSorted(quarters);
        submitted.add(new Aura(BlockPos.containing(pos).asLong(), quarters));
    }

    public void submitRing(Vec3 pos, float startSize, float increase)
    {
        rings.add(new Ring(BlockPos.containing(pos), startSize, increase));
    }

    private void applyAuras(ServerLevel sl)
    {
        //last tick's auras that are gone and auras that are new
        List<Aura> removed = new ArrayList<>(applied);
        List<Aura> added = new ArrayList<>();
        for (Aura aura : submitted)
            if (!removed.remove(aura))
                added.add(aura);

        //grow and add before shrinking and removing
        List<Utils.Duo<Aura, Aura>> shrunk = new ArrayList<>();
        for (Aura aura : added)
        {
            Aura old = null;
            for (Aura o : removed)
                if (old == null && o.center() == aura.center())
                    old = o;

            //new aura
            if (old == null)
            {
                addRange(sl, aura.center(), 0, counts[aura.radius()]);
                continue;
            }

            removed.remove(old);

            //resized in place, only the difference
            if (aura.radius() > old.radius())
                addRange(sl, aura.center(), counts[old.radius()], counts[aura.radius()]);
            else
                shrunk.add(new Utils.Duo<>(old, aura));
        }

        for (Utils.Duo<Aura, Aura> duo : shrunk)
            removeRange(sl, duo.first().center(), counts[duo.second().radius()], counts[duo.first().radius()]);

        for (Aura aura : removed)
            removeRange(sl, aura.center(), 0, counts[aura.radius()]);

        applied = submitted;
        submitted = new ArrayList<>();

        //unflip blocks left flipped from before a reload
        if (!synced)
        {
            synced = true;
            LongArrayList uncovered = new LongArrayList();
            LongIterator flippedIterator = flipped.iterator();
            while (flippedIterator.hasNext())
            {
                long pos = flippedIterator.nextLong();
                if (!coverage.containsKey(pos))
                    uncovered.add(pos);
            }

            for (int i = 0; i < uncovered.size(); i++)
                setSculk(sl, uncovered.getLong(i), false);
        }
    }

    //covers sorted offsets from index to index around the center
    private void addRange(ServerLevel sl, long center, int from, int to)
    {
        int x = BlockPos.getX(center);
        int y = BlockPos.getY(center);
        int z = BlockPos.getZ(center);

        for (int i = from; i < to; i++)
        {
            long pos = BlockPos.asLong(x + unpackX(sorted[i]), y + unpackY(sorted[i]), z + unpackZ(sorted[i]));

            //nothing in either layer
            if (isEmptySection(sl, pos)) continue;

            //newly covered
            if (coverage.addTo(pos, 1) == 0)
                setSculk(sl, pos, true);
        }
    }

    //uncovers sorted offsets from index to index around the center
    private void removeRange(ServerLevel sl, long center, int from, int to)
    {
        int x = BlockPos.getX(center);
        int y = BlockPos.getY(center);
        int z = BlockPos.getZ(center);

        for (int i = from; i < to; i++)
        {
            long pos = BlockPos.asLong(x + unpackX(sorted[i]), y + unpackY(sorted[i]), z + unpackZ(sorted[i]));
            int count = coverage.get(pos);

            //not covered
            if (count == 0) continue;

            //no longer covered
            if (count == 1)
            {
                coverage.remove(pos);
                setSculk(sl, pos, false);
            }
            else
                coverage.put(pos, count - 1);
        }
    }

    private void processRings(ServerLevel sl)
    {
        //restore blocks the rings changed last tick
        for (int i = 0; i < wave.size(); i++)
        {
            long pos = wave.getLong(i);
            setSculk(sl, pos, coverage.containsKey(pos));
        }
        wave.clear();

        List<Ring> newRings = new ArrayList<>();

        for (Ring ring : rings)
        {
            //drop rings that shrank to nothing or grew too big
            if (ring.radius() <= 0) continue;
            if (ring.radius() >= 120) continue;

            newRings.add(new Ring(ring.center(), ring.radius() + ring.increase(), ring.increase()));

            //shell as thick as the ring moves per tick, at least one block
            float thickness = Math.max(Math.abs(ring.increase()), 1);
            int outer = Math.min(Math.round(ring.radius() * 4), MAX_QUARTERS);
            int inner = Math.round((ring.radius() - thickness) * 4);
            ensureSorted(outer);
            int from = 0;
            if (inner >= 0)
                from = counts[inner];

            for (int i = from; i < counts[outer]; i++)
            {
                long pos = BlockPos.asLong(ring.center().getX() + unpackX(sorted[i]), ring.center().getY() + unpackY(sorted[i]), ring.center().getZ() + unpackZ(sorted[i]));

                //nothing in either layer
                if (isEmptySection(sl, pos)) continue;

                //growing rings sculk, shrinking rings clear
                if (setSculk(sl, pos, ring.increase() > 0))
                    wave.add(pos);
            }
        }

        rings = newRings;
    }

    //no blocks in either layer of the block's section, cached for the tick
    private boolean isEmptySection(ServerLevel sl, long pos)
    {
        long section = SectionPos.blockToSection(pos);
        if (emptySections.containsKey(section)) return emptySections.get(section);

        boolean empty = true;
        int sectionY = SectionPos.y(section);

        if (storedSections.containsKey(section))
            empty = false;
        else if (sectionY >= sl.getMinSection() && sectionY < sl.getMaxSection())
            empty = sl.getChunk(SectionPos.x(section), SectionPos.z(section)).getSection(sl.getSectionIndexFromSectionY(sectionY)).hasOnlyAir();

        emptySections.put(section, empty);
        return empty;
    }

    private void putStored(long pos, BlockState state)
    {
        //count stored blocks per section
        if (storedStates.put(pos, state) == null)
            storedSections.addTo(SectionPos.blockToSection(pos), 1);
    }

    private void removeStored(long pos)
    {
        if (storedStates.remove(pos) == null) return;

        long section = SectionPos.blockToSection(pos);
        if (storedSections.addTo(section, -1) == 1)
            storedSections.remove(section);
    }

    //swaps the block with its stored layer, returns true if the world changed
    public boolean setSculk(ServerLevel sl, long pos, boolean sculk)
    {
        if (flipped.contains(pos) == sculk) return false;

        BlockPos bp = BlockPos.of(pos);
        BlockState currentState = sl.getBlockState(bp);

        //skips transformation, only marked as flipped
        if (currentState.is(ECTags.SKIPS_SCULK_TRANSFORMATION))
        {
            if (sculk)
                flipped.add(pos);
            else
                flipped.remove(pos);
            return false;
        }

        BlockState storedState = storedStates.getOrDefault(pos, Blocks.AIR.defaultBlockState());
        if (currentState.isEmpty() && storedState.isEmpty()) return false;

        //save and remove current block entity
        CompoundTag currentTag = null;
        BlockEntity currentBE = sl.getBlockEntity(bp);
        if (currentBE != null)
        {
            currentTag = currentBE.saveWithoutMetadata(sl.registryAccess());
            sl.removeBlockEntity(bp);
        }

        CompoundTag storedTag = storedTags.remove(pos);
        sl.setBlock(bp, storedState, TimelessInstance.FLAGS);

        //load stored block entity
        BlockEntity storedBE = sl.getBlockEntity(bp);
        if (storedTag != null && storedBE != null)
        {
            storedBE.loadWithComponents(storedTag, sl.registryAccess());
            storedBE.setChanged();
        }

        //store current block
        if (currentState.isEmpty())
            removeStored(pos);
        else
            putStored(pos, currentState);

        if (currentTag != null)
            storedTags.put(pos, currentTag);

        if (sculk)
            flipped.add(pos);
        else
            flipped.remove(pos);

        return true;
    }

    //moves a block placed by the sculk structure into storage
    public void storeSculk(ServerLevel sl, BlockPos bp, BlockState state)
    {
        long pos = bp.asLong();

        if (!state.isEmpty())
            putStored(pos, state);

        //skips transformation, stays placed
        if (state.is(ECTags.SKIPS_SCULK_TRANSFORMATION)) return;

        BlockEntity be = sl.getBlockEntity(bp);
        if (be != null)
        {
            storedTags.put(pos, be.saveWithoutMetadata(sl.registryAccess()));
            sl.removeBlockEntity(bp);
        }

        sl.setBlock(bp, Blocks.AIR.defaultBlockState(), TimelessInstance.FLAGS);
    }

    //forgets both layers of a block
    public void clear(BlockPos bp)
    {
        removeStored(bp.asLong());
        storedTags.remove(bp.asLong());
        flipped.remove(bp.asLong());
    }

    public CompoundTag save()
    {
        CompoundTag tag = new CompoundTag();

        //stored states as palette indexes
        List<BlockState> palette = new ArrayList<>();
        Object2IntOpenHashMap<BlockState> indexes = new Object2IntOpenHashMap<>();
        long[] positions = new long[storedStates.size()];
        int[] states = new int[storedStates.size()];
        int i = 0;

        for (Long2ObjectMap.Entry<BlockState> entry : storedStates.long2ObjectEntrySet())
        {
            BlockState state = entry.getValue();
            if (!indexes.containsKey(state))
            {
                indexes.put(state, palette.size());
                palette.add(state);
            }

            positions[i] = entry.getLongKey();
            states[i] = indexes.getInt(state);
            i++;
        }

        //block entities
        List<Utils.Duo<Long, CompoundTag>> blockEntities = new ArrayList<>();
        for (Long2ObjectMap.Entry<CompoundTag> entry : storedTags.long2ObjectEntrySet())
            blockEntities.add(new Utils.Duo<>(entry.getLongKey(), entry.getValue()));

        ValueHelper.store("palette", BlockState.CODEC.listOf(), palette, tag);
        ValueHelper.store("positions", Codec.LONG_STREAM, Arrays.stream(positions), tag);
        ValueHelper.store("states", Codec.INT_STREAM, Arrays.stream(states), tag);
        ValueHelper.store("flipped", Codec.LONG_STREAM, Arrays.stream(flipped.toLongArray()), tag);
        ValueHelper.store("block_entities", Utils.Duo.codec(Codec.LONG, "pos", CompoundTag.CODEC, "data").listOf(), blockEntities, tag);
        return tag;
    }

    public void load(CompoundTag tag)
    {
        List<BlockState> palette = ValueHelper.read("palette", BlockState.CODEC.listOf(), tag).orElse(List.of());
        long[] positions = ValueHelper.read("positions", Codec.LONG_STREAM, tag).map(LongStream::toArray).orElse(new long[0]);
        int[] states = ValueHelper.read("states", Codec.INT_STREAM, tag).map(IntStream::toArray).orElse(new int[0]);

        for (int i = 0; i < positions.length; i++)
            putStored(positions[i], palette.get(states[i]));

        ValueHelper.read("flipped", Codec.LONG_STREAM, tag).ifPresent(o -> o.forEach(flipped::add));

        ValueHelper.read("block_entities", Utils.Duo.codec(Codec.LONG, "pos", CompoundTag.CODEC, "data").listOf(), tag)
                .orElse(List.of())
                .forEach(o -> storedTags.put(o.first().longValue(), o.second()));
    }

    static final int MAX_QUARTERS = 512;

    //block offsets sorted by distance, the first counts[quarters] are a sphere of that radius
    static int[] sorted = new int[0];
    static int[] counts = new int[0];

    //sorts offsets up to the radius in quarter blocks, with some room to grow
    static void ensureSorted(int quarters)
    {
        if (quarters < counts.length) return;

        int maxQuarters = Math.min(quarters + 32, MAX_QUARTERS);
        float maxRadius = maxQuarters / 4f + 0.5f;
        int extent = (int) Math.ceil(maxRadius);
        IntArrayList offsets = new IntArrayList();

        for (int x = -extent; x <= extent; x++)
            for (int y = -extent; y <= extent; y++)
                for (int z = -extent; z <= extent; z++)
                    if (x * x + y * y + z * z <= maxRadius * maxRadius)
                        offsets.add(packOffset(x, y, z));

        int[] array = offsets.toIntArray();
        IntArrays.quickSort(array, (a, b) -> Integer.compare(distance(a), distance(b)));

        //block centers up to half a block past the radius
        int[] newCounts = new int[maxQuarters + 1];
        int i = 0;
        for (int q = 0; q <= maxQuarters; q++)
        {
            float radius = q / 4f + 0.5f;
            while (i < array.length && distance(array[i]) <= radius * radius)
                i++;
            newCounts[q] = i;
        }

        sorted = array;
        counts = newCounts;
    }

    //squared distance of an offset
    private static int distance(int packed)
    {
        int x = Math.abs(unpackX(packed));
        int y = unpackY(packed);
        int z = Math.abs(unpackZ(packed));
        int distance = x * x + y * y + z * z;

        //diagonal corners of a layer only join with the next block along the axis
        if (x != 0 && x == z)
            distance = Math.max(distance, (x + 1) * (x + 1) + y * y);

        return distance;
    }

    static final int OFFSET_BIAS = 512;
    static final int OFFSET_MASK = 1023;

    //offsets packed as 10 bits per axis
    private static int packOffset(int x, int y, int z)
    {
        return ((x + OFFSET_BIAS) << 20) | ((y + OFFSET_BIAS) << 10) | (z + OFFSET_BIAS);
    }

    private static int unpackX(int packed)
    {
        return ((packed >> 20) & OFFSET_MASK) - OFFSET_BIAS;
    }

    private static int unpackY(int packed)
    {
        return ((packed >> 10) & OFFSET_MASK) - OFFSET_BIAS;
    }

    private static int unpackZ(int packed)
    {
        return (packed & OFFSET_MASK) - OFFSET_BIAS;
    }
}
