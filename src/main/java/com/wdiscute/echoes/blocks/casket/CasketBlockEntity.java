package com.wdiscute.echoes.blocks.casket;

import com.wdiscute.echoes.entity.misc.soul.SoulEntity;
import com.wdiscute.echoes.registry.ECBlockEntities;
import com.wdiscute.echoes.registry.ECEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class CasketBlockEntity extends BlockEntity
{
    //ticks for the halves to swing open, loot drops at the end
    public static final int OPEN_TICKS = 12;
    //ticks after opening before the casket crumbles
    public static final int REMOVE_TICKS = 50;

    public long openedAt = -1;

    //server only, rolled on click
    public List<ItemStack> pendingLoot = new ArrayList<>();
    public int pendingSouls = 0;

    public CasketBlockEntity(BlockPos pos, BlockState state)
    {
        super(ECBlockEntities.CASKET.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CasketBlockEntity be)
    {
        if (be.openedAt < 0 || !(level instanceof ServerLevel sl))
            return;

        long t = level.getGameTime() - be.openedAt;

        if (t == OPEN_TICKS)
        {
            level.playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.5F, 1.0F);

            for (ItemStack stack : be.pendingLoot)
            {
                Vec3 itemPos = Vec3.atLowerCornerWithOffset(pos, 0.5, 1.01, 0.5).offsetRandom(level.getRandom(), 0.7F);
                ItemEntity entity = new ItemEntity(level, itemPos.x(), itemPos.y(), itemPos.z(), stack);
                entity.setDefaultPickUpDelay();
                level.addFreshEntity(entity);
            }
            be.pendingLoot.clear();

            if (be.pendingSouls >= 1)
            {
                SoulEntity soulEntity = ECEntities.SOUL.get().spawn(sl, pos, MobSpawnType.TRIGGERED);
                if (soulEntity != null && be.pendingSouls > 1)
                    soulEntity.extraSoulsToSpawn = be.pendingSouls - 1;
            }
            be.pendingSouls = 0;
        }

        if (t >= REMOVE_TICKS)
            level.destroyBlock(pos, false);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, CasketBlockEntity be)
    {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;

        //soul in the center, always there and doesn't drift
        if (level.getGameTime() % 2 == 0)
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 0, 0, 0);

        //burst once the halves are open
        if (be.openedAt >= 0 && level.getGameTime() - be.openedAt == OPEN_TICKS)
            for (int i = 0; i < 12; i++)
                level.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                        x + (level.random.nextDouble() - 0.5) * 0.3,
                        y + (level.random.nextDouble() - 0.5) * 0.4,
                        z + (level.random.nextDouble() - 0.5) * 0.3,
                        (level.random.nextDouble() - 0.5) * 0.04,
                        level.random.nextDouble() * 0.04,
                        (level.random.nextDouble() - 0.5) * 0.04);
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
        if (openedAt >= 0)
            tag.putLong("opened_at", openedAt);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        openedAt = tag.contains("opened_at") ? tag.getLong("opened_at") : -1;
    }
}
