package com.wdiscute.echoes.entity.misc.portal;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.blocks.portal.PortalBlock;
import com.wdiscute.echoes.blocks.portal.PortalBlockEntity;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECEntities;
import com.wdiscute.echoes.registry.ECParticles;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.TimelessLevelEntry;
import com.wdiscute.echoes.timeless.TimelessManager;
import com.wdiscute.echoes.timeless.type.AnomalyTimelessType;
import com.wdiscute.echoes.timeless.type.HubTimelessType;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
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
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class TimelessPortalEntity extends Entity
{
    public static final float WIDTH = 0.8f;
    public static final float HEIGHT = 2f;

    //portal entities float this high above the block they stand on
    public static final double Y_OFFSET = 1.1d;

    //while looting the portal can't be used and drops the loot it was given
    public static final EntityDataAccessor<Boolean> LOOTING = SynchedEntityData.defineId(TimelessPortalEntity.class, EntityDataSerializers.BOOLEAN);

    //how long the portal takes to break down into the regen dots after closing
    public static final int DISSOLVE_TICKS = 40;

    //client side, open portal positions used for post-processing
    public static Set<BlockPos> portals = new HashSet<>();

    //server side, loot for portals that weren't loaded when their instance closed, picked up once they tick
    private static final Map<GlobalPos, List<MaybeStack>> PENDING_LOOT = new HashMap<>();

    //portal block this entity sits on, null if spawned on its own (timeless levels)
    //if set, the portal discards itself once that block is gone
    public BlockPos portalBlock = null;

    //hub instance to send players to when used outside timeless
    public UUID instanceUUID = UUID.randomUUID();

    //a run was started from this portal, it closes once that run's hub is gone
    public boolean runStarted = false;

    //anomaly level this portal leads to, null for normal portals
    @Nullable
    public ResourceLocation anomaly = null;

    List<MaybeStack> loot = new ArrayList<>();
    int lootCooldown = 0;

    //client side, ticks since the portal last opened
    public int openTicks = 0;

    //client side, ticks left of the dissolve after closing
    public int dissolveTicks = 0;
    public boolean wasRegenerating = false;

    //ticks since the portal block under was removed, discards once it's fully dissolved
    public int dyingTicks = 0;

    //client side, whether a portal block was ever seen under this portal
    boolean onBlock = false;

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
        return sl.getEntitiesOfClass(TimelessPortalEntity.class, new AABB(bp.above()), o -> o.getPortalPos().equals(bp) && o.dyingTicks == 0)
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

    //closed portal block under, waiting to reopen
    public boolean isRegenerating()
    {
        BlockState state = level().getBlockState(getPortalPos());
        if (!(state.getBlock() instanceof PortalBlock)) return false;
        return state.getValue(PortalBlock.STATE).equals(PortalBlock.State.CLOSED);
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

        //block owned portal, dissolves then discards once the block is gone
        if (portalBlock != null && !(sl.getBlockState(portalBlock).getBlock() instanceof PortalBlock))
        {
            if (dyingTicks == 0)
                TimelessManager.remove(sl.getServer(), instanceUUID);

            dyingTicks++;
            if (dyingTicks >= DISSOLVE_TICKS)
                discard();
            return;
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

        if (isRegenerating()) return;

        //close once its run is over
        if (runStarted && sl.getBlockEntity(getPortalPos()) instanceof PortalBlockEntity pbe && TimelessManager.getOrNull(sl.getServer(), instanceUUID) == null)
        {
            close(sl, pbe);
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

            //thrown out of the portal front
            RandomSource random = sl.getRandom();
            Vec3 throwDir = Vec3.directionFromRotation(0, getYRot()).scale(0.2 + random.nextFloat() * 0.15);
            entity.setDeltaMovement(throwDir.add(random.nextGaussian() * 0.04, 0.2 + random.nextFloat() * 0.1, random.nextGaussian() * 0.04));
            sl.addFreshEntity(entity);
            lootCooldown = Math.max(1, (int) Math.round(10.0 / Math.sqrt(loot.size())));
            loot.removeFirst();
        }
    }

    //closes the portal block under and starts regenerating, next run gets a new hub
    private void close(ServerLevel sl, PortalBlockEntity pbe)
    {
        BlockPos bp = getPortalPos();
        sl.setBlockAndUpdate(bp, sl.getBlockState(bp).setValue(PortalBlock.STATE, PortalBlock.State.CLOSED));
        pbe.startRegen(sl);
        TimelessManager.remove(sl.getServer(), instanceUUID);
        instanceUUID = UUID.randomUUID();
        runStarted = false;
    }

    //teleports a player that entered this portal
    //instanceUUID is the hub to send players to when outside timeless, or the anomaly instance for anomaly portals
    public void usePortal(ServerLevel sl, ServerPlayer player)
    {
        BlockPos portalPos = getPortalPos();
        MinecraftServer server = sl.getServer();

        if (anomaly != null)
        {
            enterAnomaly(sl, player);
            return;
        }

        //if player on timeless, the instance type decides where the portal leads
        if (player.level().dimension().equals(Echoes.TIMELESS))
        {
            TimelessInstance currentInstance = TimelessManager.getClosest(server, player.blockPosition());
            if (currentInstance == null)
                throw new IllegalStateException("player in timeless tried to use    a portal but there's no instances active at all. player should not be in timeless.");

            currentInstance.type.onPortalUsed(sl, currentInstance, player);
        }
        //if player not on timeless, teleport to either ongoing hub, new hub, or tutorial level
        else
        {
            ServerLevel timeless = server.getLevel(Echoes.TIMELESS);
            TimelessInstance oldHub = TimelessManager.getOrNull(server, instanceUUID);

            //everyone in the old run is dead, close it and start a new one
            if (oldHub != null && oldHub.type instanceof HubTimelessType oldHubType && !oldHubType.isAlive(timeless, oldHub))
            {
                oldHubType.closeRun(timeless, oldHub);
                TimelessManager.getSavedData(server).instances.removeIf(o -> o.phase == TimelessInstance.Phase.CLOSED);
            }

            TimelessInstance hub = TimelessManager.getOrCreate(server, instanceUUID);
            runStarted = true;

            //new run, the hub keeps the portal it started from and is tailored to the first player in
            if (!(hub.type instanceof HubTimelessType))
            {
                hub.setLevel(TimelessLevelEntry.HUB);
                hub.type.hubInstance = hub.uuid;

                if (hub.type instanceof HubTimelessType hubType)
                {
                    hubType.portalPos = portalPos;
                    hubType.portalDimension = sl.dimension().location();
                    hubType.tutorial = player.getData(ECDataAttachments.TIMELESS_DATA).maxStage() < 0;
                }
            }

            //tutorial level first if the run started there
            if (hub.type instanceof HubTimelessType hubType && hubType.tutorial)
                hubType.getOrCreateLevel(server, hub, -1).addPlayer(player);
            else
                hub.addPlayer(player);
        }
    }

    //sends the player into this portal's anomaly, building it if they're the first one in
    private void enterAnomaly(ServerLevel sl, ServerPlayer player)
    {
        MinecraftServer server = sl.getServer();
        TimelessInstance parent = TimelessManager.getClosest(server, player.blockPosition());
        if (parent == null) return;

        TimelessInstance hub = parent.getHub(server);
        TimelessInstance anomalyInstance = TimelessManager.getOrNull(server, instanceUUID);

        if (anomalyInstance == null)
        {
            TimelessLevelEntry entry = TimelessLevelEntry.get(anomaly);

            //anomaly already closed or its level no longer exists
            if (entry == null || (hub != null && hub.type instanceof HubTimelessType hubType && hubType.hasAnomaly(instanceUUID)))
            {
                discard();
                return;
            }

            anomalyInstance = TimelessManager.getOrCreate(server, instanceUUID);
            anomalyInstance.setLevel(entry);
            anomalyInstance.type.hubInstance = parent.type.hubInstance;

            if (anomalyInstance.type instanceof AnomalyTimelessType anomalyType)
            {
                anomalyType.parentInstance = parent.uuid;
                anomalyType.returnPos = BlockPos.containing(getPortalPos().above().getCenter().add(Vec3.directionFromRotation(0, getYRot()).scale(2)));
            }

            if (hub != null && hub.type instanceof HubTimelessType hubType)
                hubType.anomalies.add(new Utils.Duo<>(instanceUUID, entry.id()));
        }

        anomalyInstance.addPlayer(player);
    }

    private void tickClient()
    {
        Level level = level();
        BlockPos pos = getPortalPos();
        RandomSource random = level.getRandom();

        boolean regenerating = isRegenerating();
        boolean hasBlock = level.getBlockState(pos).getBlock() instanceof PortalBlock;

        if (hasBlock)
            onBlock = true;

        //dying once the portal block under is gone
        if (onBlock && !hasBlock)
            dyingTicks++;

        //register for post-processing, only while usable
        if (isLooting() || regenerating || dyingTicks > 0)
            portals.remove(pos);
        else
            portals.add(pos);

        openTicks++;

        //dissolve when it closes while loaded
        if (regenerating && !wasRegenerating && tickCount > 1)
            dissolveTicks = DISSOLVE_TICKS;
        else if (dissolveTicks > 0)
            dissolveTicks--;

        //last state before dying
        if (dyingTicks == 0)
            wasRegenerating = regenerating;

        //along the portal width and through its depth
        Direction front = Direction.fromYRot(getYRot());
        Direction side = front.getClockWise();

        //sculk particles pulled into the portal from its front
        if (random.nextFloat() > 0.6f)
        {
            double across = (random.nextFloat() - 0.5f) * 6;
            double out = 1.5d + random.nextFloat() * 1.5d;
            double drift = random.nextGaussian() * 0.8d;

            level.addParticle(ECParticles.SCULK_PULL.get(),
                    pos.getX() + 0.5d + side.getStepX() * across,
                    pos.getY() + 1.3d + random.nextFloat() * 2,
                    pos.getZ() + 0.5d + side.getStepZ() * across,
                    front.getStepX() * out + side.getStepX() * drift,
                    random.nextGaussian() * 0.6d,
                    front.getStepZ() * out + side.getStepZ() * drift);
        }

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
        runStarted = ValueHelper.read("run_started", Codec.BOOL, tag).orElse(false);
        anomaly = ValueHelper.read("anomaly", ResourceLocation.CODEC, tag).orElse(null);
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
        ValueHelper.store("run_started", Codec.BOOL, runStarted, tag);

        if (portalBlock != null)
            ValueHelper.store("portal_block", BlockPos.CODEC, portalBlock, tag);

        if (anomaly != null)
            ValueHelper.store("anomaly", ResourceLocation.CODEC, anomaly, tag);

        if (loot != null && !loot.isEmpty())
            ValueHelper.store("loot", MaybeStack.CODEC.listOf(), loot, tag);
    }
}
