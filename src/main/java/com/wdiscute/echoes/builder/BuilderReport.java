package com.wdiscute.echoes.builder;

import com.wdiscute.echoes.blocks.marker.TimelessMarkerBlock;
import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.echoes.timeless.TimelessLevelEntry;
import com.wdiscute.echoes.wisps.WispLanternBlockEntity;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class BuilderReport
{
    //something to fix before exporting, or only a warning
    public record Check(boolean error, Component text, Optional<BlockPos> pos)
    {
        public static final StreamCodec<RegistryFriendlyByteBuf, Check> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Check::error,
                ComponentSerialization.STREAM_CODEC, Check::text,
                ByteBufCodecs.optional(BlockPos.STREAM_CODEC), Check::pos,
                Check::new
        );
    }

    public final List<Check> checks = new ArrayList<>();

    //smallest box around every block of both sides, on the prisma side
    public @Nullable BoundingBox bounds = null;

    final Map<TimelessMarkerBlock.Type, List<BlockPos>> markers = new EnumMap<>(TimelessMarkerBlock.Type.class);
    final Long2IntOpenHashMap sections = new Long2IntOpenHashMap();
    final List<BlockPos> sculkMarkers = new ArrayList<>();
    final List<BlockPos> bannedBlocks = new ArrayList<>();
    boolean sidesDiffer = false;

    public BuilderReport(ServerLevel sl, BuilderLevel level)
    {
        BuilderMirror.applyChanges(sl);
        level.forEachBlock(sl, bp -> addBlock(sl, bp));
        level.enemies = getEnemies();
        level.chests = getMarkers(TimelessMarkerBlock.Type.CHEST).size();

        if (bounds == null)
        {
            error("empty", null);
            return;
        }

        //too big for a timeless slot
        if (bounds.getYSpan() > 360 || bounds.getXSpan() + bounds.getYSpan() + bounds.getZSpan() > 900)
            error("too_big", null, bounds.getXSpan(), bounds.getYSpan(), bounds.getZSpan());

        checkMarkers(level);

        //sculk side markers
        if (!sculkMarkers.isEmpty())
            error("sculk_marker", sculkMarkers.getFirst(), sculkMarkers.size());

        //other mods and command blocks
        if (!bannedBlocks.isEmpty())
            error("banned_block", bannedBlocks.getFirst(), sl.getBlockState(bannedBlocks.getFirst()).getBlock().getName(), bannedBlocks.size());

        checkWisps(sl, level);

        //markers in walls or over nothing
        for (Map.Entry<TimelessMarkerBlock.Type, List<BlockPos>> entry : markers.entrySet())
            for (BlockPos bp : entry.getValue())
                checkSpace(sl, entry.getKey(), bp);

        if (!sidesDiffer)
            warn("same_sides", null);

        checkStrayBlocks(sl);

        //only blocks are saved
        List<Entity> entities = sl.getEntitiesOfClass(Entity.class, AABB.of(bounds).minmax(AABB.of(bounds.moved(BuilderLevel.SIDE_OFFSET, 0, 0))),
                o -> o instanceof HangingEntity || o instanceof ArmorStand);
        if (!entities.isEmpty())
            warn("entities", entities.getFirst().blockPosition());

        if (level.weight == 0 && level.restrictions.isEmpty())
            warn("no_weight", null);

        if (TimelessLevelEntry.get(level.getId()) != null)
            warn("name_taken", null);
    }

    private void addBlock(ServerLevel sl, BlockPos bp)
    {
        BlockPos twin = BuilderLevel.getTwin(bp);
        BlockState prisma = sl.getBlockState(bp);
        BlockState sculk = sl.getBlockState(twin);
        if (prisma.isAir() && sculk.isAir()) return;

        if (bounds == null)
            bounds = new BoundingBox(bp);
        bounds.encapsulate(bp);
        sections.addTo(SectionPos.asLong(bp), 1);

        //markers
        if (prisma.is(ECBlocks.TIMELESS_MARKER))
            markers.computeIfAbsent(prisma.getValue(TimelessMarkerBlock.TYPE), o -> new ArrayList<>()).add(bp);
        else if (!prisma.is(sculk.getBlock()))
            sidesDiffer = true;

        if (sculk.is(ECBlocks.TIMELESS_MARKER))
            sculkMarkers.add(twin);

        if (isBanned(prisma))
            bannedBlocks.add(bp);
        if (isBanned(sculk))
            bannedBlocks.add(twin);
    }

    private static boolean isBanned(BlockState state)
    {
        if (state.getBlock() instanceof GameMasterBlock) return true;

        String namespace = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace();
        return !namespace.equals("minecraft") && !namespace.equals("echoes");
    }

    private void checkMarkers(BuilderLevel level)
    {
        checkSingle(TimelessMarkerBlock.Type.SPAWN_POINT);
        level.type.checkLevel(this);
    }

    private void checkWisps(ServerLevel sl, BuilderLevel level)
    {
        List<WispLanternBlockEntity> lanterns = level.getWispLanterns(sl);
        if (lanterns.isEmpty())
            warn("no_wisps", null);

        Map<ResourceLocation, BlockPos> wisps = new HashMap<>();
        for (WispLanternBlockEntity be : lanterns)
        {
            if (be.wisp == null)
            {
                error("wisp_missing_id", be.getBlockPos());
                continue;
            }

            //the same id in the same spot of both sides is one lantern
            BlockPos other = wisps.putIfAbsent(be.wisp, be.getBlockPos());
            if (other != null && !other.equals(BuilderLevel.getTwin(be.getBlockPos())))
                error("wisp_repeated_id", be.getBlockPos(), be.wisp.toString());
        }
    }

    public int getEnemies()
    {
        return getMarkers(TimelessMarkerBlock.Type.GROUND_MELEE_ENEMY).size()
               + getMarkers(TimelessMarkerBlock.Type.GROUND_RANGED_ENEMY).size()
               + getMarkers(TimelessMarkerBlock.Type.FLYING_ENEMY).size();
    }

    //needs exactly one marker of the type
    public void checkSingle(TimelessMarkerBlock.Type type)
    {
        List<BlockPos> list = getMarkers(type);
        if (list.isEmpty())
            error("marker_missing", null, type.getName());
        if (list.size() > 1)
            error("marker_repeated", list.get(1), type.getName(), list.size());
    }

    private void checkSpace(ServerLevel sl, TimelessMarkerBlock.Type type, BlockPos bp)
    {
        boolean onGround = switch (type)
        {
            case SPAWN_POINT, GROUND_MELEE_ENEMY, GROUND_RANGED_ENEMY, BOSS -> true;
            default -> false;
        };
        if (!onGround) return;

        //no room for the head
        if (sl.getBlockState(bp.above()).isSuffocating(sl, bp.above()))
            warn("marker_stuck", bp, type.getName());

        //nothing to land on
        boolean ground = false;
        for (int i = 1; i <= 8; i++)
            if (!sl.getBlockState(bp.below(i)).getCollisionShape(sl, bp.below(i)).isEmpty())
                ground = true;

        if (!ground)
            warn("marker_over_void", bp, type.getName());
    }

    //sections more than 3 sections away from the main build
    private void checkStrayBlocks(ServerLevel sl)
    {
        long biggest = 0;
        int biggestCount = 0;
        for (Long2IntMap.Entry entry : sections.long2IntEntrySet())
        {
            if (entry.getIntValue() > biggestCount)
            {
                biggest = entry.getLongKey();
                biggestCount = entry.getIntValue();
            }
        }

        LongOpenHashSet connected = new LongOpenHashSet();
        ArrayDeque<Long> next = new ArrayDeque<>();
        connected.add(biggest);
        next.add(biggest);

        while (!next.isEmpty())
        {
            long section = next.poll();
            for (int x = -3; x <= 3; x++)
                for (int y = -3; y <= 3; y++)
                    for (int z = -3; z <= 3; z++)
                    {
                        long neighbour = SectionPos.offset(section, x, y, z);
                        if (sections.containsKey(neighbour) && connected.add(neighbour))
                            next.add(neighbour);
                    }
        }

        for (long section : sections.keySet())
        {
            if (connected.contains(section)) continue;

            warn("stray_blocks", findBlock(sl, SectionPos.of(section)));
            return;
        }
    }

    private BlockPos findBlock(ServerLevel sl, SectionPos section)
    {
        for (BlockPos bp : BlockPos.betweenClosed(section.origin(), section.origin().offset(15, 15, 15)))
        {
            if (!sl.getBlockState(bp).isAir()) return bp.immutable();
            if (!sl.getBlockState(BuilderLevel.getTwin(bp)).isAir()) return BuilderLevel.getTwin(bp);
        }

        return section.center();
    }

    public List<BlockPos> getMarkers(TimelessMarkerBlock.Type type)
    {
        return markers.getOrDefault(type, List.of());
    }

    public void error(String key, @Nullable BlockPos bp, Object... args)
    {
        checks.add(new Check(true, Component.translatable("echoes.level_builder.check." + key, args), Optional.ofNullable(bp)));
    }

    public void warn(String key, @Nullable BlockPos bp, Object... args)
    {
        checks.add(new Check(false, Component.translatable("echoes.level_builder.check." + key, args), Optional.ofNullable(bp)));
    }

    //errors first
    public List<Check> getSortedChecks()
    {
        return checks.stream().sorted(Comparator.comparing(o -> !o.error())).toList();
    }

    public BlockPos getSize()
    {
        if (bounds == null) return BlockPos.ZERO;
        return new BlockPos(bounds.getXSpan(), bounds.getYSpan(), bounds.getZSpan());
    }

    public boolean hasErrors()
    {
        return checks.stream().anyMatch(Check::error);
    }
}
