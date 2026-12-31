package com.wdiscute.echoes.builder;

import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.echoes.timeless.TimelessInstance;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.LinkedHashMap;
import java.util.Map;

public class BuilderMirror
{
    //sculk version of each prisma block, blocks not in here mirror as themselves
    public static Map<Block, Block> getDefaultPairs()
    {
        Map<Block, Block> pairs = new LinkedHashMap<>();

        //gleemslate
        pairs.put(ECBlocks.GLEEMSLATE.get(), ECBlocks.SCULKED_DEEPSLATE.get());
        pairs.put(ECBlocks.GLEEMSLATE_SLAB.get(), ECBlocks.SCULKED_DEEPSLATE_SLAB.get());
        pairs.put(ECBlocks.GLEEMSLATE_STAIRS.get(), ECBlocks.SCULKED_DEEPSLATE_STAIRS.get());
        pairs.put(ECBlocks.GLEEMSLATE_WALL.get(), ECBlocks.SCULKED_DEEPSLATE_WALL.get());

        //cut gleemslate
        pairs.put(ECBlocks.CUT_GLEEMSLATE.get(), ECBlocks.SCULKED_DEEPSLATE_BRICKS.get());
        pairs.put(ECBlocks.CUT_GLEEMSLATE_SLAB.get(), ECBlocks.SCULKED_DEEPSLATE_BRICKS_SLAB.get());
        pairs.put(ECBlocks.CUT_GLEEMSLATE_STAIRS.get(), ECBlocks.SCULKED_DEEPSLATE_BRICKS_STAIRS.get());
        pairs.put(ECBlocks.CUT_GLEEMSLATE_WALL.get(), ECBlocks.SCULKED_DEEPSLATE_BRICKS_WALL.get());

        //gleemslate tiles
        pairs.put(ECBlocks.GLEEMSLATE_TILES.get(), ECBlocks.SCULKED_DEEPSLATE.get());
        pairs.put(ECBlocks.GLEEMSLATE_TILES_SLAB.get(), ECBlocks.SCULKED_DEEPSLATE_SLAB.get());
        pairs.put(ECBlocks.GLEEMSLATE_TILES_STAIRS.get(), ECBlocks.SCULKED_DEEPSLATE_STAIRS.get());
        pairs.put(ECBlocks.GLEEMSLATE_TILES_WALL.get(), ECBlocks.SCULKED_DEEPSLATE_WALL.get());

        //gleemslate bricks
        pairs.put(ECBlocks.GLEEMSLATE_BRICKS.get(), ECBlocks.SCULKED_DEEPSLATE_BRICKS.get());
        pairs.put(ECBlocks.GLEEMSLATE_BRICKS_SLAB.get(), ECBlocks.SCULKED_DEEPSLATE_BRICKS_SLAB.get());
        pairs.put(ECBlocks.GLEEMSLATE_BRICKS_STAIRS.get(), ECBlocks.SCULKED_DEEPSLATE_BRICKS_STAIRS.get());
        pairs.put(ECBlocks.GLEEMSLATE_BRICKS_WALL.get(), ECBlocks.SCULKED_DEEPSLATE_BRICKS_WALL.get());

        //decorations
        pairs.put(ECBlocks.GLEEMSLATE_GRASS.get(), Blocks.SCULK);
        pairs.put(ECBlocks.GLEEMSLATE_GRASS_SLAB.get(), ECBlocks.SCULK_SLAB.get());
        pairs.put(ECBlocks.PRISMA_LAMP.get(), ECBlocks.SCULK_LAMP.get());
        pairs.put(ECBlocks.GLEEMSLATE_PILLAR.get(), ECBlocks.SCULK_PILLAR.get());
        pairs.put(ECBlocks.TRIMMED_GLEEMSLATE.get(), ECBlocks.SCULK_PILLAR.get());
        pairs.put(ECBlocks.CHISELED_GLEEMSLATE.get(), ECBlocks.SCULKED_DEEPSLATE_BRICKS.get());
        pairs.put(Blocks.GRASS_BLOCK, Blocks.SCULK);

        //only on the prisma side
        pairs.put(ECBlocks.PRISMA_BLOCK.get(), Blocks.AIR);
        pairs.put(ECBlocks.PRISMA_PANE.get(), Blocks.AIR);
        pairs.put(ECBlocks.FLOATER.get(), Blocks.AIR);
        pairs.put(Blocks.SHORT_GRASS, Blocks.AIR);

        return pairs;
    }

    private static final Map<Block, Block> DEFAULT_PAIRS = new LinkedHashMap<>();

    public static Block getMirrored(BuilderLevel level, Block block)
    {
        if (DEFAULT_PAIRS.isEmpty())
            DEFAULT_PAIRS.putAll(getDefaultPairs());

        //markers only go on the prisma side
        if (block == ECBlocks.TIMELESS_MARKER.get()) return Blocks.AIR;

        return level.pairs.getOrDefault(block, DEFAULT_PAIRS.getOrDefault(block, block));
    }

    //default pairs with the ones of the level on top
    public static Map<Block, Block> getPairs(BuilderLevel level)
    {
        Map<Block, Block> pairs = getDefaultPairs();
        pairs.putAll(level.pairs);

        //blocks that stay the same aren't pairs
        pairs.entrySet().removeIf(o -> o.getKey() == o.getValue());
        return pairs;
    }

    //mirrors the blocks changed this tick, custom sculk blocks stay
    public static void applyChanges(ServerLevel sl)
    {
        BuilderManager manager = BuilderManager.get(sl.getServer());
        if (manager.changes.isEmpty()) return;

        Long2ObjectOpenHashMap<BlockState> changes = manager.changes;
        manager.changes = new Long2ObjectOpenHashMap<>();

        for (Long2ObjectMap.Entry<BlockState> entry : changes.long2ObjectEntrySet())
        {
            BlockPos bp = BlockPos.of(entry.getLongKey());
            BuilderLevel level = manager.getAt(bp);
            if (level == null) continue;

            Block expected = getMirrored(level, entry.getValue().getBlock());
            if (sl.getBlockState(BuilderLevel.getTwin(bp)).is(expected))
                mirror(sl, level, bp);
        }
    }

    //places the sculk version of a prisma block
    private static void mirror(ServerLevel sl, BuilderLevel level, BlockPos bp)
    {
        BlockPos twin = BuilderLevel.getTwin(bp);
        BlockState state = sl.getBlockState(bp);
        BlockState mirrored = getMirrored(level, state.getBlock()).withPropertiesOf(state);

        //keep the other side loaded for a bit
        ChunkPos chunk = new ChunkPos(twin);
        sl.getChunkSource().addRegionTicket(TicketType.PORTAL, chunk, 1, chunk.getMiddleBlockPosition(0));

        sl.setBlock(twin, mirrored, TimelessInstance.FLAGS);

        //banner patterns, signs, ...
        BlockEntity be = sl.getBlockEntity(bp);
        BlockEntity twinBE = sl.getBlockEntity(twin);
        if (be != null && twinBE != null && be.getType() == twinBE.getType())
        {
            twinBE.loadWithComponents(be.saveWithoutMetadata(sl.registryAccess()), sl.registryAccess());
            twinBE.setChanged();
            sl.sendBlockUpdated(twin, mirrored, mirrored, Block.UPDATE_CLIENTS);
        }
    }

    //replaces the sculk side of an area, custom blocks included
    public static void mirrorArea(ServerLevel sl, BuilderLevel level, BoundingBox area)
    {
        applyChanges(sl);

        level.forEachBlock(sl, bp ->
        {
            if (area.isInside(bp))
                mirror(sl, level, bp);
        });
    }

    //back to the default pairs, blocks already placed included
    public static void resetPairs(ServerLevel sl, BuilderLevel level)
    {
        applyChanges(sl);

        Map<Block, Block> old = new LinkedHashMap<>(level.pairs);
        level.pairs.clear();
        BuilderManager.get(sl.getServer()).setDirty();

        level.forEachBlock(sl, bp ->
        {
            Block sculk = old.get(sl.getBlockState(bp).getBlock());
            if (sculk != null && sl.getBlockState(BuilderLevel.getTwin(bp)).is(sculk))
                mirror(sl, level, bp);
        });
    }

    //changes the sculk version of a block, blocks already placed included
    public static void setPair(ServerLevel sl, BuilderLevel level, Block block, Block sculk)
    {
        applyChanges(sl);
        Block old = getMirrored(level, block);

        if (sculk == getDefaultPairs().getOrDefault(block, block))
            level.pairs.remove(block);
        else
            level.pairs.put(block, sculk);

        BuilderManager.get(sl.getServer()).setDirty();

        level.forEachBlock(sl, bp ->
        {
            if (sl.getBlockState(bp).is(block) && sl.getBlockState(BuilderLevel.getTwin(bp)).is(old))
                mirror(sl, level, bp);
        });
    }
}
