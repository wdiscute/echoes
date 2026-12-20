package com.wdiscute.echoes.blocks.portal;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.ECConfig;
import com.wdiscute.echoes.entity.misc.portal.TimelessPortalEntity;
import com.wdiscute.echoes.registry.ECBlockEntities;
import com.wdiscute.echoes.registry.ECSounds;
import com.wdiscute.echoes.registry.ECTriggers;
import com.wdiscute.utils.TickableBlockEntity;
import com.wdiscute.utils.Utils;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class PortalBlockEntity extends BlockEntity implements TickableBlockEntity
{
    //closed portal reopens once the game time reaches openTime
    public boolean regenerating = false;
    public long openTime = 0;
    public int regenTime = 0;

    public PortalBlockEntity(BlockPos worldPosition, BlockState blockState)
    {
        super(ECBlockEntities.PORTAL.get(), worldPosition, blockState);
    }

    @Override
    public void tickServer(ServerLevel sl, BlockPos pos, BlockState state)
    {
        TickableBlockEntity.super.tickServer(sl, pos, state);

        if ((sl.getGameTime() + pos.hashCode()) % 20 != 0) return;

        //found portal advancement for overworld players nearby
        if (sl.dimension().equals(Level.OVERWORLD))
            for (ServerPlayer player : sl.getPlayers(o -> o.blockPosition().closerThan(pos, 16)))
                ECTriggers.FOUND_PORTAL.get().trigger(player);

        //regenerate closed portals
        if (state.getValue(PortalBlock.STATE).equals(PortalBlock.State.CLOSED))
            tickRegen(sl, pos, state);

        if (!sl.areEntitiesLoaded(ChunkPos.asLong(pos))) return;

        if (TimelessPortalEntity.getAt(sl, pos) == null)
            TimelessPortalEntity.spawnForBlock(sl, pos, state.getValue(PortalBlock.FACING).toYRot());
    }

    private void tickRegen(ServerLevel sl, BlockPos pos, BlockState state)
    {
        if (!regenerating)
        {
            startRegen(sl);
            return;
        }

        if (sl.getGameTime() < openTime) return;

        //reopen
        regenerating = false;
        sl.setBlockAndUpdate(pos, state.setValue(PortalBlock.STATE, PortalBlock.State.OPEN));
        sl.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS);
        sync(sl);
    }

    //starts the timer to reopen
    public void startRegen(ServerLevel sl)
    {
        regenerating = true;
        regenTime = ECConfig.PORTAL_REGEN_TIME.get() * 20;
        openTime = sl.getGameTime() + regenTime;
        sync(sl);
    }

    //takes a percent of the time left, then flat seconds
    public void feed(ServerLevel sl, Utils.Duo<Float, Integer> feeding)
    {
        long remaining = Math.max(0, openTime - sl.getGameTime());
        remaining -= (long) (remaining * feeding.first() / 100);
        remaining -= feeding.second() * 20L;
        openTime = sl.getGameTime() + Math.max(0, remaining);
        sync(sl);

        //spread across the portal width
        double spreadX = 1.6;
        double spreadZ = 0.2;
        if (getBlockState().getValue(PortalBlock.FACING).getAxis() == Direction.Axis.X)
        {
            spreadX = 0.2;
            spreadZ = 1.6;
        }

        Vec3 center = worldPosition.getCenter().add(0, 2.3, 0);
        sl.sendParticles(ParticleTypes.SCULK_SOUL, center.x, center.y, center.z, 30, spreadX, 0.8, spreadZ, 0.02);
        sl.playSound(null, worldPosition, ECSounds.PORTAL_FEED.get(), SoundSource.BLOCKS, 1.5f, 1f);
    }

    //0 to 1, how close the portal is to reopening
    public float getRegenProgress(float partialTick)
    {
        if (level == null) return 0;
        if (regenTime <= 0) return 0;

        float remaining = openTime - level.getGameTime() - partialTick;
        return Mth.clamp(1 - remaining / regenTime, 0, 1);
    }

    private void sync(ServerLevel sl)
    {
        setChanged();
        sl.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket()
    {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries)
    {
        return saveWithoutMetadata(registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        ValueHelper.store("regenerating", Codec.BOOL, regenerating, tag);
        ValueHelper.store("open_time", Codec.LONG, openTime, tag);
        ValueHelper.store("regen_time", Codec.INT, regenTime, tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        regenerating = ValueHelper.read("regenerating", Codec.BOOL, tag).orElse(false);
        openTime = ValueHelper.read("open_time", Codec.LONG, tag).orElse(0L);
        regenTime = ValueHelper.read("regen_time", Codec.INT, tag).orElse(0);
    }
}
