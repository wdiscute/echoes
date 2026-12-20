package com.wdiscute.echoes.timeless;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.ECConfig;
import com.wdiscute.echoes.ECTags;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.SculkAura;
import com.wdiscute.echoes.blocks.portal.PortalBlock;
import com.wdiscute.echoes.entity.misc.portal.TimelessPortalEntity;
import com.wdiscute.echoes.registry.*;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.entity.misc.heart.SculkHeartEntity;
import com.wdiscute.echoes.timeless.type.AnomalyTimelessType;
import com.wdiscute.echoes.timeless.type.DefaultTimelessType;
import com.wdiscute.echoes.timeless.type.HubTimelessType;
import com.wdiscute.echoes.timeless.type.TimedTimelessType;
import com.wdiscute.echoes.timeless.type.TimelessType;
import com.wdiscute.utils.*;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

import javax.annotation.Nullable;
import java.util.*;

public class TimelessInstance
{
    public List<Utils.Duo<BlockPos, BlockState>> getSculkBlocks()
    {
        List<Utils.Duo<BlockPos, BlockState>> listToReturn = new ArrayList<>();

        for (Map.Entry<BlockPos, BlockState> entry : STORED_STATES.entrySet())
            listToReturn.add(new Utils.Duo<>(entry.getKey(), entry.getValue()));

        return listToReturn;
    }

    public List<BlockPos> getFlippedBlocks()
    {
        return FLIPPED_BLOCKS.stream().toList();
    }

    public boolean shouldTick(ServerLevel sl)
    {
        //only tick if ongoing of ending sequence
        return phase == Phase.ONGOING || phase == Phase.FINISHED;
    }

    public void setLevel(TimelessLevelEntry entry)
    {
        TimelessType newType = entry.type().copy();

        //keep run link
        newType.hubInstance = type.hubInstance;

        //keep depth the level was rolled at
        if (type instanceof DefaultTimelessType oldDefault && newType instanceof DefaultTimelessType newDefault)
            newDefault.depth = oldDefault.depth;

        timelessLevel = entry;
        type = newType;
    }

    public @Nullable TimelessInstance getHub(MinecraftServer server)
    {
        return TimelessManager.getOrNull(server, type.hubInstance);
    }

    public void attemptClose(ServerLevel sl)
    {
        //part of a run, the type decides
        if (getHub(sl.getServer()) != null)
        {
            type.attemptClose(sl, this);
            return;
        }

        //not part of a run, close once nobody is alive and grace has ended
        if (getPlayers(sl).stream().anyMatch(o -> !o.isSpectator()))
            return;

        if (grace > 0)
        {
            grace--;
            return;
        }

        List<MaybeStack> timelessLoot = new ArrayList<>();
        close(sl, timelessLoot);
        giveLoot(sl.getServer(), timelessLoot);
    }

    //removes all players and adds their timeless items to timelessLoot
    public void close(ServerLevel sl, List<MaybeStack> timelessLoot)
    {
        //do not run if already closed
        if (phase == Phase.CLOSED) return;

        //remove players
        for (ServerPlayer player : getPlayers(sl))
            removePlayer(player, timelessLoot);

        phase = Phase.CLOSED;

        //remove anomaly portal from parent
        if (type instanceof AnomalyTimelessType anomalyType)
            sl.getEntitiesOfClass(TimelessPortalEntity.class, new AABB(anomalyType.returnPos).inflate(4), o -> o.instanceUUID.equals(uuid))
                    .forEach(Entity::discard);
    }

    //hub type of the run, null if not part of a run
    private @Nullable HubTimelessType getHubType(MinecraftServer server)
    {
        TimelessInstance hub = getHub(server);
        if (hub != null && hub.type instanceof HubTimelessType hubType)
            return hubType;
        return null;
    }

    //drops loot from the portal the run started from, or at world spawn without a hub
    public void giveLoot(MinecraftServer server, List<MaybeStack> timelessLoot)
    {
        HubTimelessType hubType = getHubType(server);
        ServerLevel portalLevel = hubType == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, hubType.portalDimension));

        //no hub, drop at world spawn
        if (portalLevel == null)
        {
            ServerLevel overworld = server.overworld();
            Vec3 spawn = overworld.getSharedSpawnPos().getCenter();
            for (MaybeStack stack : timelessLoot)
                overworld.addFreshEntity(new ItemEntity(overworld, spawn.x, spawn.y, spawn.z, stack.toStack()));
            return;
        }

        portalLevel.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(hubType.portalPos), 6, hubType.portalPos);
        TimelessPortalEntity.giveLoot(portalLevel, hubType.portalPos, timelessLoot);
    }

    public void addLoot(ServerLevel sl, @Nullable Player killer, Entity killedEntity)
    {
        Level level = killedEntity.level();
        float lootCount = (float) (killedEntity.getData(ECDataAttachments.LOOT_COUNT) * ECConfig.GLOBAL_EXTRA_TIMELESS_LOOT_DROPS.getAsDouble());

        //if luck allows for the extra .X% to give an extra drop
        //example 5.3f will give 5 rolls + 30% chance of extra
        float extraDrop = lootCount % 1;
        if (sl.getRandom().nextFloat() < extraDrop)
            lootCount++;

        for (int i = 0; i < lootCount; i++)
        {
            TimelessLootEntry randomLoot = TimelessLootEntry.getRandomLoot(sl.getRandom(), this, killer, killedEntity, false);

            if (randomLoot == null)
                continue;

            for (ItemStack stack : randomLoot.rollStacks(sl.getRandom()))
            {
                ItemEntity itementity = new ItemEntity(level, killedEntity.getX(), killedEntity.getY(), killedEntity.getZ(), stack);
                itementity.setDefaultPickUpDelay();
                level.addFreshEntity(itementity);
            }
        }
    }

    public enum Phase implements StringRepresentableAutoForEnums
    {
        NEW,
        ONGOING,
        FINISHED,
        CLOSED;

        public static final Codec<Phase> CODEC = StringRepresentable.fromEnum(Phase::values);
        public static final StreamCodec<FriendlyByteBuf, Phase> STREAM_CODEC = NeoForgeStreamCodecs.enumCodec(Phase.class);
    }

    //saved data
    public final UUID uuid;
    public final BlockPos origin;
    public BlockPos spawnPoint;
    public int direction;
    public Phase phase;
    public TimelessLevelEntry timelessLevel;
    public TimelessType type;
    public int grace;

    //converted to list for saving
    public final Map<BlockPos, BlockState> STORED_STATES = new HashMap<>();
    public final Set<BlockPos> FLIPPED_BLOCKS = new HashSet<>();

    //non saved
    public float heartAuraBoost = 0;


    //anomaly marker positions found while placing the structure
    public final List<Utils.Duo<BlockPos, Direction>> anomalyMarkers = new ArrayList<>();

    List<Pair<Vec3, Float>> auras = new ArrayList<>();
    List<Pair<Vec3, Float>> oldAuras = new ArrayList<>();
    List<Utils.Trio<Vec3, Float, Float>> rings = new ArrayList<>();

    public void attemptLoad(ServerPlayer player, ServerLevel sl)
    {
        if (phase != Phase.NEW) return;

        phase = Phase.ONGOING;

        spawnStructure(sl, player);

        //anomalies don't spawn other anomalies
        if (!type.isAnomaly())
            spawnAnomalyPortal(sl, player);
        anomalyMarkers.clear();

        type.onLoad(sl, this, player);

        //spawnpoint blocks
        sl.setBlockAndUpdate(spawnPoint, Blocks.AIR.defaultBlockState());
        STORED_STATES.put(spawnPoint, Blocks.AIR.defaultBlockState());
        FLIPPED_BLOCKS.remove(spawnPoint);

        //set origin block for debug in dev
        if (!FMLLoader.isProduction())
            sl.setBlockAndUpdate(origin, Blocks.EMERALD_BLOCK.defaultBlockState());
    }

    //picks one anomaly marker and spawns an anomaly portal there if an anomaly passes its restrictions
    private void spawnAnomalyPortal(ServerLevel sl, ServerPlayer player)
    {
        if (anomalyMarkers.isEmpty()) return;

        TimelessLevelEntry anomaly = TimelessLevelEntry.getRandomLevel(sl, this, player, true);
        if (anomaly == null) return;

        Utils.Duo<BlockPos, Direction> marker = anomalyMarkers.get(sl.getRandom().nextInt(anomalyMarkers.size()));
        sl.getChunkSource().addRegionTicket(TicketType.PLAYER, new ChunkPos(marker.first()), 1, new ChunkPos(marker.first()));

        TimelessPortalEntity portal = TimelessPortalEntity.spawn(sl, marker.first().below(), marker.second().toYRot());
        portal.anomaly = anomaly.id();
    }

    public void tick(ServerLevel sl)
    {
        //add all entities with SculkAura aura w
        List<Entity> entitiesInInstance = sl.getEntities(
                (Entity) null,
                new AABB(origin).inflate(1000),
                Utils::alwaysTrue
        );

        //submit sculk auras
        entitiesInInstance.forEach(o ->
        {
            if (o instanceof SculkAura sculkAura)
            {
                if (o instanceof SculkHeartEntity)
                    submitAura(o.position(), sculkAura.getSculkAura(sl) + heartAuraBoost);

                int aura = (int) (sculkAura.getSculkAura(sl) + (heartAuraBoost < 0 ? heartAuraBoost : 0));
                if (aura != 0)
                    submitAura(o.position(), aura);
            }
        });

        //process auras
        processAuras(sl);

        //process rings
        processRings(sl);

        type.tick(sl, this);
    }

    //adds ticks to the timer if the type has one
    public void addTime(ServerLevel sl, long ticks)
    {
        if (!(type instanceof TimedTimelessType timed)) return;

        timed.setTimeToExit(timed.getTimeToExit() + ticks);
        getPlayers(sl).forEach(this::syncTime);
    }

    //sends the type's timer to the player gui
    public void syncTime(ServerPlayer player)
    {
        if (type instanceof TimedTimelessType timed)
            TimelessData.setTimeToExit(player, timed.getTimeToExit());
        else
            TimelessData.setTimeToExit(player, Long.MAX_VALUE);
    }

    public List<ServerPlayer> getPlayers(ServerLevel sl)
    {
        //get all non-spectator players within 1000 blocks from origin
        return sl.getPlayers(o -> origin.distManhattan(o.blockPosition()) < 1000);
    }

    private void processRings(ServerLevel sl)
    {
        List<Utils.Trio<Vec3, Float, Float>> newRings = new ArrayList<>();

        for (Utils.Trio<Vec3, Float, Float> ring : rings)
        {
            //drop rings that shrank to nothing, otherwise they live forever and keep auras recalculating every tick
            if (ring.second() < 120 && ring.second() >= 1)
            {
                newRings.add(new Utils.Trio<>(ring.first(), ring.second() + ring.third(), ring.third()));
                int[] offsets = RingCache.get(ring.second().intValue());
                BlockPos center = BlockPos.containing(ring.first());
                BlockPos.MutableBlockPos bp = new BlockPos.MutableBlockPos();

                for (int packed : offsets)
                {
                    bp.set(center.getX() + unpackX(packed), center.getY() + unpackY(packed), center.getZ() + unpackZ(packed));

                    if (ring.third() > 0)
                        setToSculk(sl, bp.immutable());
                    else
                        setToNotSculk(sl, bp.immutable());
                }
            }
        }

        rings.clear();
        rings.addAll(newRings);
    }

    public void submitRing(Vec3 position, float startSize, float increase)
    {
        rings.add(new Utils.Trio<>(position, startSize, increase));
    }

    public void removePlayer(ServerPlayer player, List<MaybeStack> timelessLoot)
    {
        ServerLevel sl = player.serverLevel();

        type.onPlayerRemoved(player, this);

        //set to survival
        if (player.isSpectator())
            player.setGameMode(GameType.SURVIVAL);

        //add regen
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20, 5));

        //save overworld inventory and swap to timeless inventory
        for (int i = 0; i < 100; i++)
        {
            ItemStack stack = player.getInventory().getItem(i);

            //add stack to loot if timeless
            if (stack.has(ECDataComponents.TIMELESS))
            {
                stack.remove(ECDataComponents.TIMELESS);
                timelessLoot.add(new MaybeStack(stack));
                player.getInventory().setItem(i, ItemStack.EMPTY);
                continue;
            }

            //if item should be removed, set item to empty
            if (stack.is(ECTags.REMOVED_ON_TIMELESS_EXIT))
                player.getInventory().setItem(i, ItemStack.EMPTY);
        }

        //return to the portal the run started from, or world spawn without a hub
        HubTimelessType hubType = getHubType(sl.getServer());
        ServerLevel level = hubType == null ? null : sl.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, hubType.portalDimension));
        BlockPos exitPos = hubType == null ? BlockPos.ZERO : hubType.portalPos;

        if (level == null)
        {
            level = sl.getServer().overworld();
            exitPos = level.getSharedSpawnPos();
        }

        //load dimension to return to
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(exitPos), 6, exitPos);

        //swap inventory on exit
        if (ECConfig.INVENTORY_SWAP.get())
            player.getData(ECDataAttachments.TIMELESS_INVENTORY).swap(player);

        //set time to exit so it doesn't render on gui
        TimelessData.setTimeToExit(player, Long.MAX_VALUE);

        //set currentStage to
        if (!type.isAnomaly())
        {
            TimelessData.setCurrentStage(player, type.getDepth());
            TimelessData.setMaxStage(player, Math.max(-1, type.getDepth()));
        }

        //thrown out the front of the portal
        BlockState bs = level.getBlockState(exitPos);
        if (bs.getBlock() instanceof PortalBlock)
        {
            Direction facing = bs.getValue(PortalBlock.FACING);
            Vec3 front = exitPos.getCenter().add(facing.getStepX() * 1.5, 2, facing.getStepZ() * 1.5);
            player.teleportTo(level, front.x, front.y, front.z, Set.of(), facing.toYRot(), 0);
            player.setDeltaMovement(facing.getStepX() * 0.8, 0.4, facing.getStepZ() * 0.8);
            player.hurtMarked = true;
            return;
        }

        //teleport player to timeless
        float x = sl.getRandom().nextFloat() / 2 - 0.5f;
        float z = sl.getRandom().nextFloat() / 2 - 0.5f;
        Vec3 add = exitPos.getCenter().add(x > 0 ? x + 1 : x - 1, 2, z > 0 ? z + 1 : z - 1);
        player.teleportTo(level, add.x, add.y, add.z, Set.of(), 0, 0);
    }

    public void addPlayer(ServerPlayer player)
    {
        grace = 200;
        //get timeless server level
        ServerLevel sl = player.level().getServer().getLevel(Echoes.TIMELESS);

        //player.heal(3425);

        //load dimension + structures
        attemptLoad(player, sl);

        //if player is not on timeless (hub/previous level), swap inventory
        if (!player.level().dimension().equals(Echoes.TIMELESS) && ECConfig.INVENTORY_SWAP.get())
            player.getData(ECDataAttachments.TIMELESS_INVENTORY).swap(player);

        //trigger perks
        for (PerkInstance activePerk : Perk.getActivePerks(player, ItemStack.EMPTY))
            activePerk.perk().onNewInstanceEntered(player, activePerk, this);

        //set time to exit
        syncTime(player);

        //set currentStage and maxStage
        if (!type.isAnomaly())
        {
            TimelessData.setCurrentStage(player, type.getDepth());
            TimelessData.setMaxStage(player, type.getDepth());
        }

        //remove has_lantern just in case
        player.removeData(ECDataAttachments.HAS_LANTERN);

        //make transition
        TeleportTransition trans = new TeleportTransition(sl,
                new Vec3(spawnPoint.getX(), spawnPoint.getY(), spawnPoint.getZ()),
                Vec3.ZERO,
                direction * 90 + 180,
                0,
                Utils::nothing
        );

        //teleport player to timeless
        trans.teleport(player);

        type.onPlayerAdded(player, this);
    }

    public void flipBlock(ServerLevel sl, BlockPos bp)
    {
        BlockState currentState = sl.getBlockState(bp);
        BlockState storedState = STORED_STATES.getOrDefault(bp, Blocks.AIR.defaultBlockState());

        //if block is part of skips tag, set flipped (to prevent flip attempt every tick) but don't swap states
        if (currentState.is(ECTags.SKIPS_SCULK_TRANSFORMATION))
        {
            if (FLIPPED_BLOCKS.contains(bp))
                FLIPPED_BLOCKS.remove(bp);
            else
                FLIPPED_BLOCKS.add(bp);
            return;
        }

        if (currentState.isEmpty() && storedState.isEmpty()) return;

        if (FLIPPED_BLOCKS.contains(bp))
            FLIPPED_BLOCKS.remove(bp);
        else
            FLIPPED_BLOCKS.add(bp);

        STORED_STATES.put(bp, currentState);

        sl.setBlock(bp, storedState, FLAGS);
    }

    public void setToSculk(ServerLevel sl, BlockPos bp)
    {
        BlockState currentState = sl.getBlockState(bp);
        BlockState storedState = STORED_STATES.getOrDefault(bp, Blocks.AIR.defaultBlockState());

        if (currentState.isEmpty() && storedState.isEmpty()) return;

        if (FLIPPED_BLOCKS.contains(bp))
            return;
        else
            FLIPPED_BLOCKS.add(bp);

        STORED_STATES.put(bp, currentState);

        sl.setBlock(bp, storedState, FLAGS);
    }

    public void setToNotSculk(ServerLevel sl, BlockPos bp)
    {
        BlockState currentState = sl.getBlockState(bp);
        BlockState storedState = STORED_STATES.getOrDefault(bp, Blocks.AIR.defaultBlockState());

        if (currentState.isEmpty() && storedState.isEmpty()) return;

        if (FLIPPED_BLOCKS.contains(bp))
            FLIPPED_BLOCKS.remove(bp);
        else
            return;

        STORED_STATES.put(bp, currentState);
        int flags =
                Block.UPDATE_CLIENTS
                | Block.UPDATE_KNOWN_SHAPE
                | Block.UPDATE_SUPPRESS_DROPS
                | Block.UPDATE_MOVE_BY_PISTON;

        sl.setBlock(bp, storedState, flags);
    }

    private void processAuras(ServerLevel sl)
    {
        //do not process auras in hub
        if (type instanceof HubTimelessType) return;

        //spawn particles
        auras.forEach(o ->
        {
            Vec3 pos = o.getFirst();
            float size = o.getSecond() / 3;

            //a count of 0 makes sendParticles spawn a single particle, so skip tiny or negative auras
            if ((int) size <= 0)
                return;

            sl.sendParticles(ECParticles.SCULK.get(),
                    pos.x, pos.y, pos.z, (int) size,
                    size, size, size, 0);
        });

        //don't run if auras haven't changed
        if (auras.equals(oldAuras) && rings.isEmpty())
        {
            auras.clear();
            return;
        }

        //positions stored as longs so no BlockPos is allocated per block per aura
        LongOpenHashSet currentInAura = new LongOpenHashSet();

        //add all blocks that should be in aura
        for (var aura : auras)
        {
            int[] offsets = SphereCache.get(aura.getSecond().intValue());
            BlockPos center = BlockPos.containing(aura.getFirst());

            for (int packed : offsets)
                currentInAura.add(BlockPos.asLong(
                        center.getX() + unpackX(packed),
                        center.getY() + unpackY(packed),
                        center.getZ() + unpackZ(packed)));
        }

        //un-flip blocks not on aura
        List<BlockPos> toFlip = new ArrayList<>();

        for (BlockPos bp : FLIPPED_BLOCKS)
            if (!currentInAura.contains(bp.asLong()))
                toFlip.add(bp);

        for (BlockPos bp : toFlip)
            flipBlock(sl, bp);

        //flip unflipped blocks
        //filter blocks in aura to blocks which are currently not flipped, flip them and store
        LongIterator iterator = currentInAura.iterator();
        while (iterator.hasNext())
        {
            BlockPos bp = BlockPos.of(iterator.nextLong());
            if (!FLIPPED_BLOCKS.contains(bp))
                flipBlock(sl, bp);
        }

        oldAuras.clear();
        oldAuras.addAll(auras);
        auras.clear();
    }

    public void submitAura(Vec3 pos, float radius)
    {
        auras.add(Pair.of(pos, radius));
    }

    private TimelessLevelEntry spawnStructure(ServerLevel sl, ServerPlayer player)
    {
        //no level picked yet, roll one
        if (timelessLevel == TimelessLevelEntry.HUB && !(type instanceof HubTimelessType))
        {
            TimelessLevelEntry randomLevel = TimelessLevelEntry.getRandomLevel(sl, this, player, false);

            if (randomLevel == null)
                return null;

            setLevel(randomLevel);
        }

        //actually spawn structure
        doSpawnStructure(sl, timelessLevel.id().withSuffix("/sculk_"), true, player);
        doSpawnStructure(sl, timelessLevel.id().withSuffix("/prisma_"), false, player);
        return timelessLevel;
    }

    private void doSpawnStructure(ServerLevel sl, ResourceLocation template, boolean sculk, ServerPlayer player)
    {
        StructureTemplateManager manager = sl.getStructureManager();
        StructurePlaceSettings placeSettings = new StructurePlaceSettings().setKnownShape(false);

        for (int i = 0; i < 26; i++)
        {
            String letter = String.valueOf((char) ('a' + i));

            for (int j = 0; j < 9; j++)
            {
                for (int k = 0; k < 9; k++)
                {
                    //from a00 to k99
                    ResourceLocation id = template.withSuffix(letter + (j + 1) + (k + 1));
                    Optional<StructureTemplate> st = manager.get(id);

                    //if "structure_`letter``i`" doesn't exist, skip to next
                    if (st.isEmpty())
                        break;

                    BlockPos placementBP = origin.offset(j * 48, k * 48, i * 48);
                    st.get().placeInWorld(sl, placementBP, origin,
                            placeSettings, StructureBlockEntity.createRandom(0), 2 | (0));

                    //run processors for each block in structure bounds
                    for (int x = placementBP.getX(); x < placementBP.getX() + 48; x++)
                        for (int y = placementBP.getY(); y < placementBP.getY() + 48; y++)
                            for (int z = placementBP.getZ(); z < placementBP.getZ() + 48; z++)
                                TimelessProcessor.process(this, sl, sl.getBlockState(new BlockPos(x, y, z)), new BlockPos(x, y, z), sculk, player);
                }
            }
        }
    }

    private static final int OFFSET_BIAS = 512;
    private static final int OFFSET_MASK = 1023;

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

    public static final class RingCache
    {
        private static final int[] EMPTY = new int[0];
        private static final Map<Integer, int[]> CACHE = new HashMap<>();

        public static void init(int maxRadius)
        {
            for (int r = 1; r <= maxRadius; r++)
                CACHE.put(r, buildRing(r));
        }

        public static int[] get(int radius)
        {
            if (radius <= 0)
                return EMPTY;
            return CACHE.computeIfAbsent(radius, RingCache::buildRing);
        }

        private static int[] buildRing(int radius)
        {
            IntArrayList shell = new IntArrayList();

            int r2 = radius * radius;
            int inner2 = (radius - 1) * (radius - 1);

            for (int x = -radius; x <= radius; x++)
            {
                int xx = x * x;

                for (int y = -radius; y <= radius; y++)
                {
                    int yy = y * y;

                    if (xx + yy > r2)
                        continue;

                    int maxZ = (int) Math.floor(Math.sqrt(r2 - xx - yy));

                    for (int z = -maxZ; z <= maxZ; z++)
                    {
                        int d2 = xx + yy + z * z;

                        if (d2 >= inner2)
                            shell.add(packOffset(x, y, z));
                    }
                }
            }

            return shell.toIntArray();
        }
    }

    public static final class SphereCache
    {
        private static final Map<Integer, int[]> CACHE = new HashMap<>();

        public static void init(int maxRadius)
        {
            CACHE.put(0, new int[0]);
            for (int r = 1; r <= maxRadius; r++)
                CACHE.put(r, buildSphere(r));
        }

        public static int[] get(int radius)
        {
            int[] offsets = CACHE.get(Math.max(0, radius));
            if (offsets == null)
                throw new IllegalStateException("radius " + radius + " not cached");
            return offsets;
        }

        private static int[] buildSphere(int radius)
        {
            IntArrayList blocks = new IntArrayList();

            int r2 = radius * radius;

            for (int z = -radius; z <= radius; z++)
            {
                int z2 = z * z;

                int sliceRadius = (int) Math.floor(Math.sqrt(r2 - z2));
                int sliceR2 = sliceRadius * sliceRadius;

                for (int y = -sliceRadius; y <= sliceRadius; y++)
                {
                    int xMax = (int) Math.floor(Math.sqrt(sliceR2 - y * y));

                    for (int x = -xMax; x <= xMax; x++)
                        blocks.add(packOffset(x, y, z));
                }
            }

            return blocks.toIntArray();
        }
    }

    public static final int FLAGS =
            Block.UPDATE_CLIENTS
            | Block.UPDATE_KNOWN_SHAPE
            | Block.UPDATE_SUPPRESS_DROPS
            | Block.UPDATE_MOVE_BY_PISTON;

    public TimelessInstance(UUID uuid,
                            BlockPos origin, BlockPos spawnPoint,
                            int direction,
                            Phase phase,
                            List<Utils.Duo<BlockPos, BlockState>> storedStates,
                            List<BlockPos> flippedStates,
                            TimelessLevelEntry structure,
                            Optional<TimelessType> type,
                            CompoundTag typeData,
                            int grace
    )
    {
        this.grace = grace;
        this.uuid = uuid;
        this.origin = origin;
        this.spawnPoint = spawnPoint;
        this.direction = direction;
        this.phase = phase;
        storedStates.forEach(o -> STORED_STATES.put(o.first(), o.second()));
        FLIPPED_BLOCKS.addAll(flippedStates);
        this.timelessLevel = structure;
        this.type = type.orElseGet(() -> structure.type().copy());
        this.type.load(typeData);
    }

    public static TimelessInstance create(UUID uuid, BlockPos origin)
    {
        return new TimelessInstance(
                uuid,
                origin,
                origin,
                0,
                Phase.NEW,
                List.of(),
                List.of(),
                TimelessLevelEntry.HUB,
                Optional.of(new DefaultTimelessType()),
                new CompoundTag(),
                200
        );
    }

    public static final Codec<TimelessInstance> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    UUIDUtil.CODEC.fieldOf("uuid").forGetter(o -> o.uuid),
                    BlockPos.CODEC.fieldOf("origin").forGetter(o -> o.origin),
                    BlockPos.CODEC.optionalFieldOf("spawn_point", BlockPos.ZERO).forGetter(o -> o.spawnPoint),
                    Codec.INT.optionalFieldOf("direction", 0).forGetter(o -> o.direction),
                    Phase.CODEC.fieldOf("phase").forGetter(o -> o.phase),
                    Utils.Duo.codec(BlockPos.CODEC, BlockState.CODEC).listOf().fieldOf("stored_states").forGetter(TimelessInstance::getSculkBlocks),
                    BlockPos.CODEC.listOf().fieldOf("flipped_blocks").forGetter(TimelessInstance::getFlippedBlocks),
                    TimelessLevelEntry.CODEC.fieldOf("level").forGetter(o -> o.timelessLevel),
                    TimelessType.CODEC.optionalFieldOf("type").forGetter(o -> Optional.of(o.type)),
                    CompoundTag.CODEC.optionalFieldOf("type_data", new CompoundTag()).forGetter(o -> o.type.save()),
                    Codec.INT.optionalFieldOf("grace", 200).forGetter(o -> o.grace)
            ).apply(instance, TimelessInstance::new));
}
