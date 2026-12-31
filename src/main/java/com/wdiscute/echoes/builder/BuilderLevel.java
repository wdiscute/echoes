package com.wdiscute.echoes.builder;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.restrictions.DepthRestriction;
import com.wdiscute.echoes.restrictions.Restriction;
import com.wdiscute.echoes.timeless.TimelessLevelEntry;
import com.wdiscute.echoes.timeless.TimelessManager;
import com.wdiscute.echoes.timeless.type.BossShortcutTimelessType;
import com.wdiscute.echoes.timeless.type.DefaultTimelessType;
import com.wdiscute.echoes.timeless.type.KillEnemiesTimelessType;
import com.wdiscute.echoes.timeless.type.TimelessType;
import com.wdiscute.echoes.wisps.WispLanternBlockEntity;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.LongStream;

public class BuilderLevel
{
    //blocks between the prisma side and the sculk side
    public static final int SIDE_OFFSET = TimelessManager.SLOT_SPACING / 2;

    //new every time the game starts
    public static final UUID SESSION = UUID.randomUUID();

    public static final Codec<Map<Block, Block>> PAIRS_CODEC = Codec.unboundedMap(BuiltInRegistries.BLOCK.byNameCodec(), BuiltInRegistries.BLOCK.byNameCodec());

    public static final Codec<TimelessType> TYPE_CODEC = Codec.withAlternative(TimelessType.CODEC, Codec.STRING, BuilderLevel::getOldType);

    public static final Codec<BuilderLevel> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    UUIDUtil.CODEC.fieldOf("uuid").forGetter(o -> o.uuid),
                    Codec.INT.fieldOf("slot").forGetter(o -> o.slot),
                    Codec.STRING.fieldOf("name").forGetter(o -> o.name),
                    Codec.STRING.fieldOf("author").forGetter(o -> o.author),
                    TYPE_CODEC.fieldOf("type").forGetter(o -> o.type),
                    Codec.INT.fieldOf("depth").forGetter(o -> o.depth),
                    Codec.BOOL.fieldOf("beaten").forGetter(o -> o.beaten),
                    Codec.BOOL.fieldOf("changed").forGetter(o -> o.changed),
                    PAIRS_CODEC.fieldOf("pairs").forGetter(o -> o.pairs),
                    Codec.LONG_STREAM.fieldOf("chunks").forGetter(o -> Arrays.stream(o.chunks.toLongArray())),
                    ResourceLocation.CODEC.optionalFieldOf("template").forGetter(o -> o.template),
                    Codec.INT.optionalFieldOf("enemies", 0).forGetter(o -> o.enemies),
                    Codec.INT.optionalFieldOf("chests", 0).forGetter(o -> o.chests),
                    UUIDUtil.CODEC.optionalFieldOf("deleted_in").forGetter(o -> o.deletedIn),
                    Codec.INT.optionalFieldOf("weight", 10).forGetter(o -> o.weight),
                    Restriction.CODEC.listOf().optionalFieldOf("restrictions", getDefaultRestrictions()).forGetter(o -> o.restrictions)
            ).apply(instance, BuilderLevel::new)
    );

    public final UUID uuid;
    public final int slot;
    public String name;
    public String author;
    public TimelessType type;
    //depth playtests run at
    public int depth;
    public boolean beaten;
    //edited since the last playtest started
    public boolean changed;
    //sculk versions that differ from the default ones
    public final Map<Block, Block> pairs;
    //prisma side chunks that had a block placed in them, on either side
    public final LongOpenHashSet chunks;
    //built-in level it was imported from, its blocks are placed the first time they're needed
    public Optional<ResourceLocation> template;
    //markers placed
    public int enemies;
    public int chests;
    //session it was deleted in, can be restored until the game restarts
    public Optional<UUID> deletedIn;
    //how often and where it shows up in runs
    public int weight;
    public final List<Restriction> restrictions;

    public BuilderLevel(UUID uuid, int slot, String name, String author, TimelessType type, int depth, boolean beaten, boolean changed, Map<Block, Block> pairs, LongStream chunks, Optional<ResourceLocation> template, int enemies, int chests, Optional<UUID> deletedIn, int weight, List<Restriction> restrictions)
    {
        this.uuid = uuid;
        this.slot = slot;
        this.name = name;
        this.author = author;
        this.type = type;
        this.depth = depth;
        this.beaten = beaten;
        this.changed = changed;
        this.pairs = new HashMap<>(pairs);
        this.chunks = new LongOpenHashSet(chunks.toArray());
        this.template = template;
        this.enemies = enemies;
        this.chests = chests;
        this.deletedIn = deletedIn;
        this.weight = weight;
        this.restrictions = new ArrayList<>(restrictions);
    }

    //middle of the prisma side
    public BlockPos getCenter()
    {
        return TimelessManager.getSlotOrigin(slot).atY(64).offset(SIDE_OFFSET / 2, 0, TimelessManager.SLOT_SPACING / 2);
    }

    public boolean isInSlot(BlockPos bp)
    {
        BlockPos origin = TimelessManager.getSlotOrigin(slot);
        if (Math.floorDiv(bp.getX(), TimelessManager.SLOT_SPACING) * TimelessManager.SLOT_SPACING != origin.getX()) return false;
        return Math.floorDiv(bp.getZ(), TimelessManager.SLOT_SPACING) * TimelessManager.SLOT_SPACING == origin.getZ();
    }

    //left half of every slot
    public static boolean isPrismaSide(BlockPos bp)
    {
        return Math.floorMod(bp.getX(), TimelessManager.SLOT_SPACING) < SIDE_OFFSET;
    }

    //same position on the other side
    public static BlockPos getTwin(BlockPos bp)
    {
        return isPrismaSide(bp) ? bp.east(SIDE_OFFSET) : bp.west(SIDE_OFFSET);
    }

    public void addChunk(BlockPos bp)
    {
        chunks.add(ChunkPos.asLong(isPrismaSide(bp) ? bp : getTwin(bp)));
    }

    //every prisma side position with a block near it, on either side
    public void forEachBlock(ServerLevel sl, Consumer<BlockPos> consumer)
    {
        for (long pos : chunks.toLongArray())
        {
            ChunkPos chunkPos = new ChunkPos(pos);
            LevelChunk chunk = sl.getChunk(chunkPos.x, chunkPos.z);
            LevelChunk twin = sl.getChunk(chunkPos.x + SectionPos.blockToSectionCoord(SIDE_OFFSET), chunkPos.z);

            for (int i = 0; i < chunk.getSectionsCount(); i++)
            {
                if (chunk.getSection(i).hasOnlyAir() && twin.getSection(i).hasOnlyAir()) continue;

                BlockPos corner = chunkPos.getBlockAt(0, SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i)), 0);
                for (BlockPos bp : BlockPos.betweenClosed(corner, corner.offset(15, 15, 15)))
                    consumer.accept(bp.immutable());
            }
        }
    }

    //wisp lanterns placed on both sides
    public List<WispLanternBlockEntity> getWispLanterns(ServerLevel sl)
    {
        List<WispLanternBlockEntity> lanterns = new ArrayList<>();
        for (long pos : chunks.toLongArray())
        {
            ChunkPos chunkPos = new ChunkPos(pos);
            List<BlockEntity> blockEntities = new ArrayList<>(sl.getChunk(chunkPos.x, chunkPos.z).getBlockEntities().values());
            blockEntities.addAll(sl.getChunk(chunkPos.x + SectionPos.blockToSectionCoord(SIDE_OFFSET), chunkPos.z).getBlockEntities().values());

            for (BlockEntity be : blockEntities)
                if (be instanceof WispLanternBlockEntity lantern)
                    lanterns.add(lantern);
        }

        return lanterns;
    }

    //name as it's used in ids and files
    public String getSlug()
    {
        String slug = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
        return slug.isEmpty() ? "level" : slug;
    }

    //id the level has once exported
    public ResourceLocation getId()
    {
        return Echoes.rl("timeless/" + getSlug());
    }

    //same as the levels of the mod, depth -1 is the starter
    public static List<Restriction> getDefaultRestrictions()
    {
        return List.of(new DepthRestriction(0));
    }

    //level as it's added to the game once exported
    public TimelessLevelEntry getEntry()
    {
        return new TimelessLevelEntry(getId(), weight, restrictions.stream().map(o -> o.forLevel(getId())).toList(), type);
    }

    //uses the settings of an existing level
    public void copyEntry(TimelessLevelEntry entry)
    {
        type = getBuildableType(entry.type());
        weight = entry.weight();
        restrictions.clear();
        restrictions.addAll(entry.restrictions());
    }

    //closest type the level builder can edit
    public static TimelessType getBuildableType(TimelessType type)
    {
        return type.isBuildable() ? type : new DefaultTimelessType();
    }

    //types were saved as a word before
    private static TimelessType getOldType(String name)
    {
        return switch (name)
        {
            case "kill_enemies" -> new KillEnemiesTimelessType();
            case "boss" -> new BossShortcutTimelessType();
            default -> new DefaultTimelessType();
        };
    }
}
