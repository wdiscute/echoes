package com.wdiscute.echoes.timeless;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.ECConfig;
import com.wdiscute.echoes.ECTags;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.SculkAura;
import com.wdiscute.echoes.entity.misc.lantern.LanternEntity;
import com.wdiscute.echoes.entity.misc.portal.TimelessPortalEntity;
import com.wdiscute.echoes.entity.misc.specter.SpecterEntity;
import com.wdiscute.echoes.network.ECCBPlaySoundPayload;
import com.wdiscute.echoes.registry.*;
import com.wdiscute.echoes.entity.misc.heart.SculkHeartEntity;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.utils.*;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.MobSpawnType;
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
import net.neoforged.neoforge.network.PacketDistributor;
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

    public void setDepth(int depth)
    {
        this.depth = depth;
    }

    public boolean shouldTick(ServerLevel sl)
    {
        //only tick if ongoing of ending sequence
        return phase == Phase.ONGOING || phase == Phase.FINISHED;
    }

    public void attemptClose(ServerLevel sl)
    {
        //if hub
        if (isHub())
        {
            TimelessInstance maybeInstance = TimelessManager.getOrNull(sl.getServer(), linkedInstance);

            //if no players in isHub
            if (getPlayers(sl).isEmpty())
            {
                //if no linked instance, close
                if (maybeInstance == null)
                    close(sl);
                else
                    //if linked instance, delegate closing to the instance
                    if (maybeInstance.phase == Phase.CLOSED)
                        close(sl);
            }
        }
        //if not hub
        else
        {
            //close if time expired
            if (timeToExit < sl.getGameTime())
            {
                close(sl);
                return;
            }

            //close if marked as finished (heart destroyed) and has no players and grace has ended
            if (getPlayers(sl).stream().filter(o -> !o.isSpectator()).findAny().isEmpty())
            {
                if (grace > 0)
                {
                    grace--;
                    return;
                }
                close(sl);
            }
        }
    }

    private void close(ServerLevel sl)
    {
        //do not run if already closed
        if (phase == Phase.CLOSED) return;

        //remove players
        List<ServerPlayer> players = getPlayers(sl);
        List<MaybeStack> timelessLoot = new ArrayList<>();
        for (ServerPlayer player : players)
            removePlayer(player, timelessLoot);

        phase = Phase.CLOSED;

        //set loot
        ServerLevel levelToReturn = sl.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, portalDimension));

        if (levelToReturn != null)
        {
            levelToReturn.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(portalPos), 6, portalPos);
            TimelessPortalEntity.giveLoot(levelToReturn, portalPos, timelessLoot);
        }
    }

    public boolean isHub()
    {
        return depth == 0;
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

            if (randomLoot != null)
            {
                ItemStack itemstack = randomLoot.stack().toStack();
                for (int j = 0; j < itemstack.getCount(); j++)
                {
                    itemstack.set(ECDataComponents.TIMELESS, UUID.randomUUID());
                    ItemEntity itementity = new ItemEntity(level, killedEntity.getX(), killedEntity.getY(), killedEntity.getZ(), itemstack.copyWithCount(1));
                    itementity.setDefaultPickUpDelay();
                    level.addFreshEntity(itementity);
                }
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
    public long timeToExit;
    public BlockPos portalPos;
    public ResourceLocation portalDimension;
    public int depth;
    public UUID linkedInstance;
    public TimelessLevelEntry timelessLevel;

    //converted to list for saving
    public final Map<BlockPos, BlockState> STORED_STATES = new HashMap<>();
    public final Set<BlockPos> FLIPPED_BLOCKS = new HashSet<>();

    //non saved
    public int closingSequence = -1;
    public float heartAuraBoost = 0;
    public static final int CLOSING_PORTAL_TICK = 130;

    public int grace = 2000;

    List<Pair<Vec3, Float>> auras = new ArrayList<>();
    List<Pair<Vec3, Float>> oldAuras = new ArrayList<>();
    List<Utils.Trio<Vec3, Float, Float>> rings = new ArrayList<>();

    public void attemptLoad(ServerPlayer player, ServerLevel sl, BlockPos portalPos, ResourceLocation portalDimension)
    {
        if (phase != Phase.NEW) return;
        TimelessData timelessData = player.getData(ECDataAttachments.TIMELESS_DATA);

        phase = Phase.ONGOING;

        if (depth == Integer.MIN_VALUE)
            depth = timelessData.maxStage();

        this.portalDimension = portalDimension;
        this.portalPos = portalPos;

        spawnStructure(sl, TimelessData.get(player).levelsCompleted());

        //set time to exit to ticks from json + config
        //this.timeToExit = sl.getGameTime() + (entry == null ? 1200 : entry.ticks()) + ECConfig.GLOBAL_EXTRA_TIMELESS_DURATION.get();
        this.timeToExit = Long.MAX_VALUE;

        //if first level, no time limit
        if (depth == -1)
            this.timeToExit = Long.MAX_VALUE;

        //if hub apply hub linking logic
        if (isHub())
        {
            //set outside portal link to the new isHub
            ServerLevel overworld = sl.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, portalDimension));
            TimelessPortalEntity portal = TimelessPortalEntity.getAt(overworld, portalPos);
            if (portal != null)
                portal.instanceUUID = uuid;

            setTime(sl, Long.MAX_VALUE);
            phase = Phase.FINISHED;
        }

        //spawnpoint blocks
        sl.setBlockAndUpdate(spawnPoint, Blocks.AIR.defaultBlockState());
        STORED_STATES.put(spawnPoint, Blocks.AIR.defaultBlockState());
        FLIPPED_BLOCKS.remove(spawnPoint);

        //set origin block for debug in dev
        if (!FMLLoader.isProduction())
            sl.setBlockAndUpdate(origin, Blocks.EMERALD_BLOCK.defaultBlockState());
    }

    public void onHeartHit(ServerLevel sl, SculkHeartEntity heartEntity)
    {
        //play sound
        sl.playSound(null, heartEntity.blockPosition(), SoundEvents.SCULK_BLOCK_PLACE, SoundSource.HOSTILE, 1f, 1f);

        //set to rain
        sl.setRainLevel(1);

        //remove timer
        setTime(sl, Long.MAX_VALUE);

        if (closingSequence == -1)
            closingSequence = 0;
    }

    public SculkHeartEntity getHeart(ServerLevel sl)
    {
        List<SculkHeartEntity> list = sl.getEntitiesOfClass(
                SculkHeartEntity.class,
                new AABB(origin).inflate(1000)
        );

        if (!list.isEmpty())
            return list.getFirst();

        return null;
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

        //closing sequence logic
        if (closingSequence != -1)
        {
            sl.setRainLevel(sl.getRainLevel(0) + 0.02f);

            //increase closing sequence
            closingSequence++;

            if (closingSequence < 15)
                heartAuraBoost++;

            SculkHeartEntity heart = getHeart(sl);
            if (heart != null)
            {
                //sync closing progress for the core spin
                heart.getEntityData().set(SculkHeartEntity.CLOSING, closingSequence);

                if (closingSequence == 1)
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("shriek", 1, 1));

                if (closingSequence == 20)
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("shriek", 0.4f, 0.8f));

                if (closingSequence == 40)
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("shriek", 1, 1.3f));

                if (closingSequence == 60)
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("shriek", 0.3f, 1f));

                if (closingSequence == 80)
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("shriek", 1, 0.4f));

                if (closingSequence == 100)
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("shriek", 1, 0.5f));

                if (closingSequence == 70)
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("beacon_deactivate", 1, 1f));

                if (closingSequence == 70)
                    submitRing(heart.position(), 30, -1);

                if (closingSequence == 90)
                    submitRing(heart.position(), 30, -1);

                if (closingSequence == 90)
                {
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("beacon_deactivate", 1, 1f));

                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("beacon_activate", 1, 1f));
                }

                if (closingSequence > CLOSING_PORTAL_TICK - 15)
                    heartAuraBoost--;

                if (closingSequence == CLOSING_PORTAL_TICK)
                {
                    //spawn portal where the heart was
                    float portalYRot = Direction.fromYRot(180 - heart.getYRot()).toYRot();
                    TimelessPortalEntity.spawn(sl, heart.blockPosition().below(), portalYRot);
                }

                if (closingSequence == CLOSING_PORTAL_TICK + 3)
                {
                    //sets phase to finishing (not closed, so it doest get removed)
                    phase = Phase.FINISHED;

                    entitiesInInstance.forEach(o ->
                    {
                        if (o instanceof LanternEntity)
                            o.remove(Entity.RemovalReason.DISCARDED);
                    });

                    //remove heard
                    heart.remove(Entity.RemovalReason.DISCARDED);
                }
            }

            if (closingSequence > CLOSING_PORTAL_TICK + 30)
                closingSequence = -1;
        }
    }

    private long getTimeToExit(ServerLevel sl)
    {
        if (isHub())
        {
            TimelessInstance maybeInstance = TimelessManager.getOrNull(sl.getServer(), linkedInstance);
            if (maybeInstance == null)
                return timeToExit;
            else
                return maybeInstance.getTimeToExit(sl);
        }
        return timeToExit;
    }

    public void setTime(ServerLevel sl, long ticks)
    {
        timeToExit = ticks;
        getPlayers(sl).forEach(o -> TimelessData.setTimeToExit(o, timeToExit));
    }

    public void addTime(ServerLevel sl, long ticks)
    {
        timeToExit = timeToExit + ticks;
        getPlayers(sl).forEach(o -> TimelessData.setTimeToExit(o, timeToExit));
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

    public void killPlayer(ServerPlayer sp)
    {
        ServerLevel sl = sp.serverLevel();

        //if on hub on tutorial, kick out
        if (isHub() || depth == -1)
        {
            if (getPlayers(sl).isEmpty())
                grace = 0;
            close(sp.serverLevel());
            return;
        }

        //set to spectator
        if (sp.getY() < -64)
            sp.teleportTo(sp.getX(), -64, sp.getZ());
        SpecterEntity specter = ECEntities.SPECTER.get().spawn(sl, sp.blockPosition(), MobSpawnType.TRIGGERED);
        specter.setPlayer(sp);
        specter.setPos(sp.position());
        sp.setGameMode(GameType.SPECTATOR);
        grace = 60;
    }

    public void removePlayer(ServerPlayer player, List<MaybeStack> timelessLoot)
    {
        ServerLevel sl = player.serverLevel();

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

        //make transition or use respawn point if no pos/dim is set
        ServerLevel level = sl.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, portalDimension));
        if (level == null)
            level = sl.getServer().getLevel(Level.OVERWORLD);

        //load dimension to return to
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(portalPos), 6, portalPos);

        //swap inventory on exit
        if (ECConfig.INVENTORY_SWAP.get())
            player.getData(ECDataAttachments.TIMELESS_INVENTORY).swap(player);

        //set time to exit so it doesn't render on gui
        TimelessData.setTimeToExit(player, Long.MAX_VALUE);

        //set currentStage to
        TimelessData.setCurrentStage(player, depth);
        TimelessData.setMaxStage(player, Math.max(-1, depth));

        //teleport player to timeless
        float x = sl.getRandom().nextFloat() / 2 - 0.5f;
        float z = sl.getRandom().nextFloat() / 2 - 0.5f;
        Vec3 add = portalPos.getCenter().add(x > 0 ? x + 1 : x - 1, 2, z > 0 ? z + 1 : z - 1);
        player.teleportTo(level, add.x, add.y, add.z, Set.of(), 0, 0);
    }

    public void addPlayer(ServerPlayer player, BlockPos portalPos, ResourceLocation portalDimension)
    {
        grace = 200;
        //get timeless server level
        ServerLevel sl = player.level().getServer().getLevel(Echoes.TIMELESS);

        //player.heal(3425);

        //load dimension + structures
        attemptLoad(player, sl, portalPos, portalDimension);

        //if player is not on timeless (hub/previous level), swap inventory
        if (!player.level().dimension().equals(Echoes.TIMELESS) && ECConfig.INVENTORY_SWAP.get())
            player.getData(ECDataAttachments.TIMELESS_INVENTORY).swap(player);

        //trigger perks
        for (PerkInstance activePerk : Perk.getActivePerks(player, ItemStack.EMPTY))
            activePerk.perk().onNewInstanceEntered(player, activePerk, this);

        //set time to exit
        TimelessData.setTimeToExit(player, getTimeToExit(sl));

        //set currentStage
        TimelessData.setCurrentStage(player, depth);

        //set maxStage
        TimelessData.setMaxStage(player, depth);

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

        if (depth != 0)
        {
            //display name
            player.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("echoes." + timelessLevel.id().toLanguageKey())));

            //display depth
            player.displayClientMessage(
                    depth == -1 ? Component.literal("Depth ???") :
                            Component.literal("Depth " + depth), true
            );
        }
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
        //do not process auras in isHub
        if (isHub()) return;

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

    private TimelessLevelEntry spawnStructure(ServerLevel sl, Counter<ResourceLocation> levelsCompleted)
    {
        if (timelessLevel == TimelessLevelEntry.HUB && !isHub())
        {
            //get template structure path
            TimelessLevelEntry randomLevel = TimelessLevelEntry.HUB;
            if (!isHub())
            {
                randomLevel = TimelessLevelEntry.getRandomLevel(sl, levelsCompleted, this, null);

                if (randomLevel == null)
                    return null;
            }
            timelessLevel = randomLevel;
        }

        //actually spawn structure
        doSpawnStructure(sl, timelessLevel.id().withSuffix("/sculk_"), true);
        doSpawnStructure(sl, timelessLevel.id().withSuffix("/prisma_"), false);
        return timelessLevel;
    }

    private void doSpawnStructure(ServerLevel sl, ResourceLocation template, boolean sculk)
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
                                TimelessProcessor.process(this, sl, sl.getBlockState(new BlockPos(x, y, z)), new BlockPos(x, y, z), sculk);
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
                            long lastsUntil,
                            ResourceLocation portalDimension,
                            BlockPos portalPos,
                            int stage,
                            UUID nextInstance,
                            TimelessLevelEntry structure
    )
    {
        this.uuid = uuid;
        this.origin = origin;
        this.spawnPoint = spawnPoint;
        this.direction = direction;
        this.phase = phase;
        this.timeToExit = lastsUntil;
        this.portalDimension = portalDimension;
        this.portalPos = portalPos;
        this.depth = stage;
        this.linkedInstance = nextInstance;
        storedStates.forEach(o -> STORED_STATES.put(o.first(), o.second()));
        FLIPPED_BLOCKS.addAll(flippedStates);
        this.timelessLevel = structure;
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
                Long.MAX_VALUE,
                Echoes.MISSINGNO,
                BlockPos.ZERO,
                Integer.MIN_VALUE,
                UUID.randomUUID(),
                TimelessLevelEntry.HUB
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
                    Codec.LONG.optionalFieldOf("lasts_until", Long.MAX_VALUE).forGetter(o -> o.timeToExit),
                    ResourceLocation.CODEC.fieldOf("portal_dim").forGetter(o -> o.portalDimension),
                    BlockPos.CODEC.optionalFieldOf("portal_pos", BlockPos.ZERO).forGetter(o -> o.portalPos),
                    Codec.INT.fieldOf("currentStage").forGetter(o -> o.depth),
                    UUIDUtil.CODEC.fieldOf("next_instance").forGetter(o -> o.linkedInstance),
                    TimelessLevelEntry.CODEC.fieldOf("level").forGetter(o -> o.timelessLevel)
            ).apply(instance, TimelessInstance::new));
}
