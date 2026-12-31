package com.wdiscute.echoes.timeless;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.ECConfig;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.blocks.portal.PortalBlock;
import com.wdiscute.echoes.builder.BuilderManager;
import com.wdiscute.echoes.builder.BuilderSession;
import com.wdiscute.echoes.entity.misc.portal.TimelessPortalEntity;
import com.wdiscute.echoes.mixin.ServerGamePacketListenerAccessor;
import com.wdiscute.echoes.registry.*;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.timeless.type.AnomalyTimelessType;
import com.wdiscute.echoes.timeless.type.DefaultTimelessType;
import com.wdiscute.echoes.timeless.type.HubTimelessType;
import com.wdiscute.echoes.timeless.type.TimedTimelessType;
import com.wdiscute.echoes.timeless.type.TimelessType;
import com.wdiscute.echoes.wisps.WispAPI;
import com.wdiscute.utils.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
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

    //closes right away if nobody is alive, the whole run if part of one
    public void closeIfNobodyAlive(ServerLevel sl)
    {
        TimelessInstance hub = getHub(sl.getServer());
        if (hub != null && hub.type instanceof HubTimelessType hubType)
        {
            if (!hubType.isAlive(sl, hub))
                hubType.closeRun(sl, hub);
            return;
        }

        if (getPlayers(sl).stream().anyMatch(o -> !o.isSpectator())) return;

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

        for (int i = 0; i < (int) lootCount; i++)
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
    //level being playtested from the builder, null in normal runs
    public @Nullable UUID builderLevel;
    public final SculkAuraProcessor aura = new SculkAuraProcessor();
    //wisp lanterns of both sides
    public final List<Utils.Duo<BlockPos, ResourceLocation>> wisps;

    //non saved
    //anomaly marker positions found while placing the structure
    public final List<Utils.Duo<BlockPos, Direction>> anomalyMarkers = new ArrayList<>();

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
        aura.clear(spawnPoint);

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
        //process sculk auras
        aura.tick(sl, this);

        tickWisps(sl);

        type.tick(sl, this);
    }

    //wisps nearby hum and tick, only for players that didn't free them
    private void tickWisps(ServerLevel sl)
    {
        if (wisps.isEmpty()) return;

        //hum every 3 seconds with 4 ticks over it
        long time = sl.getGameTime() % 60;
        if (time % 10 != 0) return;
        if (time > 30) return;

        for (ServerPlayer player : getPlayers(sl))
        {
            if (player.isSpectator()) continue;

            for (Utils.Duo<BlockPos, ResourceLocation> wisp : wisps)
            {
                Vec3 pos = wisp.first().getCenter();
                if (player.getEyePosition().distanceTo(pos) > 12) continue;
                if (WispAPI.has(player, wisp.second())) continue;

                if (time == 0)
                    sendSound(player, ECSounds.WISP_HUM.get(), pos, 1);

                //tic tac
                sendSound(player, ECSounds.WISP_TICK.get(), pos, time % 20 == 0 ? 1.8F : 1.4F);
            }
        }
    }

    private static void sendSound(ServerPlayer player, SoundEvent sound, Vec3 pos, float pitch)
    {
        player.connection.send(new ClientboundSoundPacket(Holder.direct(sound), SoundSource.BLOCKS, pos.x, pos.y, pos.z, 1, pitch, player.getRandom().nextLong()));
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
        //get all players within 1000 blocks from origin
        return sl.getPlayers(o -> origin.distManhattan(o.blockPosition()) < 1000);
    }

    //if the position is inside this instance's slot
    public boolean isInSlot(BlockPos bp)
    {
        if (Math.floorDiv(bp.getX(), TimelessManager.SLOT_SPACING) * TimelessManager.SLOT_SPACING != origin.getX()) return false;
        return Math.floorDiv(bp.getZ(), TimelessManager.SLOT_SPACING) * TimelessManager.SLOT_SPACING == origin.getZ();
    }

    public void removePlayer(ServerPlayer player, List<MaybeStack> timelessLoot)
    {
        ServerLevel sl = player.serverLevel();

        type.onPlayerRemoved(player, this);

        //playtest over, back to the builder
        if (player.hasData(ECDataAttachments.PLAYTEST_RETURN))
        {
            if (phase == Phase.FINISHED && !player.isSpectator())
                BuilderManager.setBeaten(player, this);

            BuilderSession.endPlaytest(player);
            return;
        }

        //set to survival
        if (player.isSpectator())
            player.setGameMode(GameType.SURVIVAL);

        //add regen
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20, 5));

        //add timeless items to loot
        timelessLoot.addAll(TimelessInventory.takeTimelessItems(player));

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

        //set currentStage and maxStage
        if (!type.isAnomaly())
        {
            TimelessData.setCurrentStage(player, type.getDepth());
            TimelessData.setMaxStage(player, Math.max(-1, type.getDepth()));
        }

        //reset the floating kick counter
        resetFloating(player);

        //thrown out the front of the portal, looking back at it
        BlockState bs = level.getBlockState(exitPos);
        if (bs.getBlock() instanceof PortalBlock)
        {
            Direction facing = bs.getValue(PortalBlock.FACING);
            Vec3 front = exitPos.getCenter().add(facing.getStepX() * 1.5, 2, facing.getStepZ() * 1.5);
            player.teleportTo(level, front.x, front.y, front.z, Set.of(), facing.getOpposite().toYRot(), 0);
            player.setDeltaMovement(facing.getStepX() * 0.8, 0.4, facing.getStepZ() * 0.8);
            player.hurtMarked = true;
            return;
        }

        //teleport player next to the exit position
        float x = sl.getRandom().nextFloat() / 2 - 0.5f;
        float z = sl.getRandom().nextFloat() / 2 - 0.5f;
        Vec3 add = exitPos.getCenter().add(x > 0 ? x + 1 : x - 1, 2, z > 0 ? z + 1 : z - 1);
        player.teleportTo(level, add.x, add.y, add.z, Set.of(), 0, 0);
    }

    //clears the server side floating kick counter
    public static void resetFloating(ServerPlayer player)
    {
        ServerGamePacketListenerAccessor connection = (ServerGamePacketListenerAccessor) player.connection;
        connection.echoes$setClientIsFloating(false);
        connection.echoes$setAboveGroundTickCount(0);
    }

    public void addPlayer(ServerPlayer player)
    {
        grace = 200;
        //get timeless server level
        ServerLevel sl = player.level().getServer().getLevel(Echoes.TIMELESS);

        //if player is not on timeless (hub/previous level), swap inventory
        if (!player.level().dimension().equals(Echoes.TIMELESS) && ECConfig.INVENTORY_SWAP.get() && !player.hasData(ECDataAttachments.PLAYTEST_RETURN))
            player.getData(ECDataAttachments.TIMELESS_INVENTORY).swap(player);

        //load dimension + structures
        attemptLoad(player, sl);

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

    private void spawnStructure(ServerLevel sl, ServerPlayer player)
    {
        //no level picked yet, roll one
        if (timelessLevel == TimelessLevelEntry.HUB && !(type instanceof HubTimelessType))
        {
            TimelessLevelEntry randomLevel = TimelessLevelEntry.getRandomLevel(sl, this, player, false);

            if (randomLevel == null) return;

            setLevel(randomLevel);
        }

        //actually spawn structure
        doSpawnStructure(sl, "sculk", true, player);
        doSpawnStructure(sl, "prisma", false, player);
    }

    private void doSpawnStructure(ServerLevel sl, String layer, boolean sculk, ServerPlayer player)
    {
        StructureTemplateManager manager = sl.getStructureManager();

        //whole layer in one structure
        Optional<StructureTemplate> whole = manager.get(timelessLevel.id().withSuffix("/" + layer));
        if (whole.isPresent())
        {
            placeTemplate(sl, whole.get(), origin, sculk, player);
            return;
        }

        //layer split into 48 block pieces, from a11 to z99
        for (int i = 0; i < 26; i++)
        {
            String letter = String.valueOf((char) ('a' + i));

            for (int j = 0; j < 9; j++)
            {
                for (int k = 0; k < 9; k++)
                {
                    ResourceLocation id = timelessLevel.id().withSuffix("/" + layer + "_" + letter + (j + 1) + (k + 1));
                    Optional<StructureTemplate> piece = manager.get(id);

                    //if the piece doesn't exist, skip to next
                    if (piece.isEmpty())
                        break;

                    placeTemplate(sl, piece.get(), origin.offset(j * 48, k * 48, i * 48), sculk, player);
                }
            }
        }
    }

    //places a structure of any size and runs processors for each of its blocks
    private void placeTemplate(ServerLevel sl, StructureTemplate template, BlockPos corner, boolean sculk, ServerPlayer player)
    {
        template.placeInWorld(sl, corner, origin,
                new StructurePlaceSettings().setKnownShape(false), StructureBlockEntity.createRandom(0), 2);

        for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(template.getSize()).offset(-1, -1, -1)))
        {
            BlockState state = sl.getBlockState(pos);
            if (state.isAir()) continue;

            BlockPos bp = pos.immutable();
            TimelessProcessor.process(this, sl, state, bp, sculk, player);

            //leave nothing from the sculk layer in the world
            if (sculk)
                sl.setBlock(bp, Blocks.AIR.defaultBlockState(), FLAGS);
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
                            CompoundTag auraData,
                            TimelessLevelEntry structure,
                            Optional<TimelessType> type,
                            CompoundTag typeData,
                            int grace,
                            Optional<UUID> builderLevel,
                            List<Utils.Duo<BlockPos, ResourceLocation>> wisps
    )
    {
        this.wisps = new ArrayList<>(wisps);
        this.builderLevel = builderLevel.orElse(null);
        this.grace = grace;
        this.uuid = uuid;
        this.origin = origin;
        this.spawnPoint = spawnPoint;
        this.direction = direction;
        this.phase = phase;
        aura.load(auraData);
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
                new CompoundTag(),
                TimelessLevelEntry.HUB,
                Optional.of(new DefaultTimelessType()),
                new CompoundTag(),
                200,
                Optional.empty(),
                List.of()
        );
    }

    public static final Codec<TimelessInstance> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    UUIDUtil.CODEC.fieldOf("uuid").forGetter(o -> o.uuid),
                    BlockPos.CODEC.fieldOf("origin").forGetter(o -> o.origin),
                    BlockPos.CODEC.optionalFieldOf("spawn_point", BlockPos.ZERO).forGetter(o -> o.spawnPoint),
                    Codec.INT.optionalFieldOf("direction", 0).forGetter(o -> o.direction),
                    Phase.CODEC.fieldOf("phase").forGetter(o -> o.phase),
                    CompoundTag.CODEC.optionalFieldOf("aura", new CompoundTag()).forGetter(o -> o.aura.save()),
                    TimelessLevelEntry.CODEC.fieldOf("level").forGetter(o -> o.timelessLevel),
                    TimelessType.CODEC.optionalFieldOf("type").forGetter(o -> Optional.of(o.type)),
                    CompoundTag.CODEC.optionalFieldOf("type_data", new CompoundTag()).forGetter(o -> o.type.save()),
                    Codec.INT.optionalFieldOf("grace", 200).forGetter(o -> o.grace),
                    UUIDUtil.CODEC.optionalFieldOf("builder_level").forGetter(o -> Optional.ofNullable(o.builderLevel)),
                    Utils.Duo.codec(BlockPos.CODEC, "pos", ResourceLocation.CODEC, "wisp").listOf().optionalFieldOf("wisps", List.of()).forGetter(o -> o.wisps)
            ).apply(instance, TimelessInstance::new));
}
