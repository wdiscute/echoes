package com.wdiscute.echoes.entity.misc.portal;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.blocks.portal.PortalBlock;
import com.wdiscute.echoes.blocks.portal.PortalBlockEntity;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECEntities;
import com.wdiscute.echoes.registry.ECParticles;
import com.wdiscute.echoes.timeless.TimelessData;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.TimelessManager;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class TimelessPortalEntity extends Entity
{
    public static final float WIDTH = 0.8f;
    public static final float HEIGHT = 2f;

    //portal entities float this high above the block they stand on
    public static final double Y_OFFSET = 1.1d;

    //while looting the portal is hidden, can't be used, and drops the loot it was given
    public static final EntityDataAccessor<Boolean> LOOTING = SynchedEntityData.defineId(TimelessPortalEntity.class, EntityDataSerializers.BOOLEAN);

    //client side, open portal positions used for post-processing
    public static Set<BlockPos> portals = new HashSet<>();

    //server side, loot for portals that weren't loaded when their instance closed, picked up once they tick
    private static final Map<GlobalPos, List<MaybeStack>> PENDING_LOOT = new HashMap<>();

    //portal block this entity sits on, null if spawned on its own (timeless levels)
    //if set, the portal discards itself once that block is gone or not open anymore
    public BlockPos portalBlock = null;

    //hub instance to send players to when used outside timeless
    public UUID instanceUUID = UUID.randomUUID();

    List<MaybeStack> loot = new ArrayList<>();
    int lootCooldown = 0;

    public TimelessPortalEntity(EntityType<?> type, Level level)
    {
        super(type, level);
        noPhysics = true;
    }

    //spawns a portal standing on top of bp like a portal block would
    public static TimelessPortalEntity spawn(ServerLevel sl, BlockPos bp, float yRot)
    {
        TimelessPortalEntity portal = new TimelessPortalEntity(ECEntities.TIMELESS_PORTAL.get(), sl);
        portal.moveTo(bp.getX() + 0.5d, bp.getY() + Y_OFFSET, bp.getZ() + 0.5d, yRot, 0);
        sl.addFreshEntity(portal);
        return portal;
    }

    //spawns a portal owned by the portal block at bp
    public static TimelessPortalEntity spawnForBlock(ServerLevel sl, BlockPos bp, float yRot)
    {
        TimelessPortalEntity portal = new TimelessPortalEntity(ECEntities.TIMELESS_PORTAL.get(), sl);
        portal.portalBlock = bp;
        portal.moveTo(bp.getX() + 0.5d, bp.getY() + Y_OFFSET, bp.getZ() + 0.5d, yRot, 0);
        sl.addFreshEntity(portal);
        return portal;
    }

    //portal entity whose portal pos is bp, null if none is loaded
    public static TimelessPortalEntity getAt(ServerLevel sl, BlockPos bp)
    {
        return sl.getEntitiesOfClass(TimelessPortalEntity.class, new AABB(bp.above()), o -> o.getPortalPos().equals(bp))
                .stream()
                .findFirst()
                .orElse(null);
    }

    //gives loot to the portal at bp, or holds it until that portal ticks if it isn't loaded
    public static void giveLoot(ServerLevel sl, BlockPos bp, List<MaybeStack> loot)
    {
        TimelessPortalEntity portal = getAt(sl, bp);

        if (portal != null)
            portal.setLooting(loot);
        else
            PENDING_LOOT.computeIfAbsent(GlobalPos.of(sl.dimension(), bp), o -> new ArrayList<>()).addAll(loot);
    }

    public static BlockPos getClosestOpenPortal(BlockPos pos)
    {
        float closest = 100000;
        BlockPos closestBP = BlockPos.ZERO;

        for (BlockPos portal : portals)
        {
            int maybeNewDistance = pos.distManhattan(portal);

            if (maybeNewDistance < closest)
            {
                closest = maybeNewDistance;
                closestBP = portal;
            }
        }

        return closestBP;
    }

    public boolean isLooting()
    {
        return entityData.get(LOOTING);
    }

    public void setLooting(List<MaybeStack> loot)
    {
        //add to loot (add instead of setting so hub loot doesn't replace the current loot when closing instances
        this.loot = new ArrayList<>(this.loot);
        this.loot.addAll(loot);

        entityData.set(LOOTING, true);
        lootCooldown = 60;
    }

    //the block pos this portal acts as, the block below the entity (where a portal block would be)
    public BlockPos getPortalPos()
    {
        return BlockPos.containing(getX(), Math.round(getY() - Y_OFFSET), getZ());
    }

    //3 wide along the portal plane, 3 tall, 1 deep through it
    //centered on the block 2 above the portal pos (the old portal block trigger)
    public AABB getTriggerArea()
    {
        BlockPos pos = getPortalPos();
        double centerY = pos.getY() + 2.5d;

        //facing axis is the depth, the other horizontal axis is the width
        Direction.Axis depthAxis = Direction.fromYRot(getYRot()).getAxis();

        double halfX = depthAxis == Direction.Axis.X ? 0.5d : 1.5d;
        double halfZ = depthAxis == Direction.Axis.Z ? 0.5d : 1.5d;

        return new AABB(
                getX() - halfX, centerY - 1.5d, getZ() - halfZ,
                getX() + halfX, centerY + 1.5d, getZ() + halfZ);
    }

    @Override
    public void tick()
    {
        super.tick();

        if (level().isClientSide())
        {
            tickClient();
            return;
        }

        ServerLevel sl = (ServerLevel) level();

        //block owned portal, discard if the block is gone or not open anymore
        if (portalBlock != null)
        {
            BlockState state = sl.getBlockState(portalBlock);
            if (!(state.getBlock() instanceof PortalBlock) || !state.getValue(PortalBlock.STATE).equals(PortalBlock.State.OPEN))
            {
                TimelessManager.remove(sl.getServer(), instanceUUID);
                discard();
                return;
            }
        }

        //pick up loot given while this portal wasn't loaded
        List<MaybeStack> pending = PENDING_LOOT.remove(GlobalPos.of(sl.dimension(), getPortalPos()));
        if (pending != null)
            setLooting(pending);

        if (isLooting())
        {
            tickLooting(sl);
            return;
        }

        for (ServerPlayer player : sl.getEntitiesOfClass(Player.class, getTriggerArea())
                .stream()
                .filter(o -> !o.isSpectator())
                .map(o -> ((ServerPlayer) o))
                .toList())
            usePortal(sl, player);
    }

    private void tickLooting(ServerLevel sl)
    {
        BlockPos bp = getPortalPos();

        if (loot == null || loot.isEmpty())
        {
            entityData.set(LOOTING, false);
            sl.playSound(null, bp, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS);

            //close the portal block under
            if (sl.getBlockEntity(bp) instanceof PortalBlockEntity)
            {
                sl.setBlockAndUpdate(bp, sl.getBlockState(bp).setValue(PortalBlock.STATE, PortalBlock.State.CLOSED));
                TimelessManager.remove(sl.getServer(), instanceUUID);
                discard();
            }
            return;
        }

        lootCooldown--;

        if (lootCooldown > 10 && sl.getRandom().nextFloat() > 0.9)
        {
            Vec3 center = bp.above().getCenter();
            sl.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z,
                    1, 0, 0, 0, 0);

            sl.playSound(null, bp.above(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.3f, 0.3f);
        }

        //drop item
        if (lootCooldown <= 0)
        {
            Vec3 itemPos = Vec3.atLowerCornerWithOffset(bp, 0.5, 2, 0.5).add(0, sl.getRandom().nextFloat() / 2, 0);
            ItemEntity entity = new ItemEntity(sl, itemPos.x(), itemPos.y(), itemPos.z(), loot.getFirst().toStack());
            entity.setDefaultPickUpDelay();
            sl.addFreshEntity(entity);
            lootCooldown = Math.max(1, (int) Math.round(10.0 / Math.sqrt(loot.size())));
            loot.removeFirst();
        }
    }

    //teleports a player that entered this portal
    //instanceUUID is the hub to send players to when outside timeless, the portal pos is where they get sent back to
    public void usePortal(ServerLevel sl, ServerPlayer player)
    {
        BlockPos portalPos = getPortalPos();
        int maxStage = player.getData(ECDataAttachments.TIMELESS_DATA).maxStage();

        //if player on timeless
        MinecraftServer server = sl.getServer();
        if (player.level().dimension().equals(Echoes.TIMELESS))
        {
            TimelessInstance currentInstance = TimelessManager.getClosest(server, player.blockPosition());
            if (currentInstance == null)
                throw new IllegalStateException("player in timeless tried to use    a portal but there's no instances active at all. player should not be in timeless.");

            //if on hub
            if(currentInstance.isHub())
            {
                //end hub
                currentInstance.depth = 0;
                currentInstance.phase = TimelessInstance.Phase.FINISHED;

                //get linked
                TimelessInstance linked = TimelessManager.getOrCreate(server, currentInstance.linkedInstance);

                //if linked has no stage
                if(linked.depth == Integer.MIN_VALUE)
                    linked.depth = maxStage;

                //linked instance (non-hub) should link with hub
                linked.linkedInstance = currentInstance.uuid;

                linked.addPlayer(player, currentInstance.portalPos, currentInstance.portalDimension);
            }
            //if not on hub
            else
            {
                //if is in tutorial
                if(currentInstance.depth == -1)
                {
                    TimelessInstance hub = TimelessManager.getOrCreate(server, currentInstance.linkedInstance);
                    hub.setDepth(0);
                    hub.portalDimension = currentInstance.portalDimension;
                    hub.portalPos = currentInstance.portalPos;
                    hub.addPlayer(player, currentInstance.portalPos, currentInstance.portalDimension);
                }
                //not in tutorial
                else
                {
                    TimelessInstance hub = TimelessManager.getOrNull(server, currentInstance.linkedInstance);

                    //if hub not linked (something went wrong!)
                    if(hub == null)
                    {
                        currentInstance.removePlayer(player, new ArrayList<>());
                        return;
                    }

                    TimelessInstance nextInstance;
                    //get next instance
                    {
                        //if hub is linked and hub's link is not where you're already at, set nextInstance to hub's link
                        //this only happens if 2 players are in the same "ground" and one player jumps 2 levels ahead
                        if(hub.isHub() && !hub.linkedInstance.equals(currentInstance.uuid))
                            nextInstance = TimelessManager.getOrCreate(server, hub.linkedInstance);
                        else
                            nextInstance = TimelessManager.getOrCreate(server, UUID.randomUUID());
                    }

                    //if nextInstance has no stage
                    if(nextInstance.depth == Integer.MIN_VALUE)
                        nextInstance.depth = maxStage + 1;

                    hub.linkedInstance = nextInstance.uuid;
                    nextInstance.linkedInstance = hub.uuid;

                    TimelessData.increaseStageCount(player, currentInstance.timelessLevel.id());

                    //add player to next instance
                    nextInstance.addPlayer(player, currentInstance.portalPos, currentInstance.portalDimension);

                    //add spectators to new instance
                    currentInstance.getPlayers(sl)
                            .stream()
                            .filter(Player::isSpectator)
                            .forEach(o ->
                            {
                                //set to survival
                                o.setGameMode(GameType.SURVIVAL);
                                nextInstance.addPlayer(o, currentInstance.portalPos, currentInstance.portalDimension);
                            });
                }
            }
        }
        //if player not on timeless, teleport to either ongoing hub, new hub, or tutorial level
        else
        {
            TimelessInstance hub = TimelessManager.getOrCreate(server, instanceUUID);
            //set stage to either 0 (hub) or -1 if player never reached hub
            hub.depth = Math.min(0, player.getData(ECDataAttachments.TIMELESS_DATA).maxStage());
            //add player to either current ongoing instance or make a new one
            hub.addPlayer(player, portalPos, sl.dimension().location());
        }
    }

    private void tickClient()
    {
        Level level = level();
        BlockPos pos = getPortalPos();
        RandomSource random = level.getRandom();

        //register for post-processing, only while usable
        if (isLooting())
            portals.remove(pos);
        else
            portals.add(pos);

        //sculk particles close
        if (random.nextFloat() > 0.8f)
            level.addParticle(ECParticles.SCULK.get(),
                    (double) pos.getX() + random.nextFloat(), (double) pos.getY() + 1.3d + random.nextFloat() * 2, (double) pos.getZ() + random.nextFloat(),
                    0f, 0f, 0f);

        //sculk particles far
        if (random.nextFloat() > 0.8f)
            level.addParticle(ECParticles.SCULK.get(),
                    (double) pos.getX() + random.nextInt(8) - 4 + random.nextFloat(),
                    (double) pos.getY() + random.nextInt(3) - 1.5f + 1.3d + random.nextFloat() * 2,
                    (double) pos.getZ() + random.nextInt(8) - 4 + random.nextFloat(), 0, 0, 0);

        if (random.nextFloat() > 0.9f)
            level.addParticle(ParticleTypes.SCULK_SOUL,
                    (double) pos.getX() + random.nextFloat(), (double) pos.getY() + 1.1d + random.nextFloat() / 10, (double) pos.getZ() + random.nextFloat(),
                    0f, 0f, 0f);

        Vec3 center = pos.getCenter();

        //sounds
        if (random.nextFloat() > 0.99f)
            level.playLocalSound(center.x, center.y, center.z,
                    SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.BLOCKS, 1, 0.3f, false);

        if (random.nextFloat() > 0.99f)
            level.playLocalSound(center.x, center.y, center.z,
                    SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.BLOCKS, 1, 1f, false);
    }

    @Override
    public void onClientRemoval()
    {
        super.onClientRemoval();

        //unregister from post-processing
        portals.remove(getPortalPos());
    }

    @Override
    public AABB getBoundingBoxForCulling()
    {
        //streaks fly out of the edges
        return getBoundingBox().inflate(5);
    }

    @Override
    public boolean isPickable()
    {
        return false;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount)
    {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
        builder.define(LOOTING, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag)
    {
        instanceUUID = ValueHelper.read("instance_uuid", Codec.STRING, tag).map(UUID::fromString).orElseGet(UUID::randomUUID);
        portalBlock = ValueHelper.read("portal_block", BlockPos.CODEC, tag).orElse(null);
        loot = new ArrayList<>(ValueHelper.read("loot", MaybeStack.CODEC.listOf(), tag).orElse(List.of()));

        if (!loot.isEmpty())
        {
            entityData.set(LOOTING, true);
            lootCooldown = 60;
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag)
    {
        ValueHelper.store("instance_uuid", Codec.STRING, instanceUUID.toString(), tag);

        if (portalBlock != null)
            ValueHelper.store("portal_block", BlockPos.CODEC, portalBlock, tag);

        if (loot != null && !loot.isEmpty())
            ValueHelper.store("loot", MaybeStack.CODEC.listOf(), loot, tag);
    }
}
