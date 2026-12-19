package com.wdiscute.echoes.blocks.crystal;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.blocks.PrismaPaneBlock;
import com.wdiscute.echoes.blocks.barrier.PrismaBarrierBlock;
import com.wdiscute.echoes.network.ECCBBarrierShatterPayload;
import com.wdiscute.echoes.registry.ECBlockEntities;
import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ResonanceCrystalBlockEntity extends BlockEntity
{
    public int duration = 100;
    public long litUntil = 0;
    public boolean solved = false;

    //barrier blocks left to shatter, nearest first
    public List<BlockPos> shatter = new ArrayList<>();
    public float shatterReach = 0;

    public ResonanceCrystalBlockEntity(BlockPos pos, BlockState state)
    {
        super(ECBlockEntities.RESONANCE_CRYSTAL.get(), pos, state);
    }

    public int getChannel()
    {
        return getBlockState().getValue(ResonanceCrystalBlock.CHANNEL);
    }

    public boolean isLit()
    {
        return getBlockState().getValue(ResonanceCrystalBlock.LIT);
    }

    public void hit(ServerLevel sl)
    {
        if (solved) return;

        litUntil = sl.getGameTime() + duration;
        sl.setBlock(worldPosition, getBlockState().setValue(ResonanceCrystalBlock.LIT, true), Block.UPDATE_ALL);
        sl.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.5F, 1.2F);
        setChanged();
        sl.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);

        trySolve(sl);
    }

    private void trySolve(ServerLevel sl)
    {
        int channel = getChannel();
        List<ResonanceCrystalBlockEntity> crystals = new ArrayList<>();
        List<BlockPos> barriers = new ArrayList<>();

        //crystals and barriers on the same channel
        for (BlockEntity be : nearby(sl, worldPosition))
        {
            if (be instanceof ResonanceCrystalBlockEntity crystal && crystal.getChannel() == channel)
                crystals.add(crystal);

            if (be.getBlockState().is(ECBlocks.PRISMA_BARRIER) && be.getBlockState().getValue(PrismaBarrierBlock.CHANNEL) == channel)
                barriers.add(be.getBlockPos());
        }

        //a crystal is still dark
        if (crystals.stream().anyMatch(o -> !o.isLit())) return;

        //every crystal stays lit
        for (ResonanceCrystalBlockEntity crystal : crystals)
        {
            crystal.solved = true;
            crystal.setChanged();
            sl.sendBlockUpdated(crystal.worldPosition, crystal.getBlockState(), crystal.getBlockState(), Block.UPDATE_CLIENTS);
        }

        sl.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2.0F, 0.6F);
        sl.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.5F);

        if (barriers.isEmpty()) return;

        //shatters outwards from this crystal
        barriers.sort(Comparator.comparingDouble(o -> o.distSqr(worldPosition)));
        shatter = barriers;
        shatterReach = (float) Math.sqrt(barriers.getFirst().distSqr(worldPosition));
        setChanged();
    }

    public static void serverTick(ServerLevel sl, BlockPos pos, BlockState state, ResonanceCrystalBlockEntity be)
    {
        //fades out
        if (!be.solved && state.getValue(ResonanceCrystalBlock.LIT) && sl.getGameTime() >= be.litUntil)
        {
            sl.setBlock(pos, state.setValue(ResonanceCrystalBlock.LIT, false), Block.UPDATE_ALL);
            sl.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_STEP, SoundSource.BLOCKS, 1.0F, 0.5F);
        }

        if (!be.shatter.isEmpty())
            be.tickShatter(sl);
    }

    private void tickShatter(ServerLevel sl)
    {
        //spreads 0.8 blocks a tick
        shatterReach += 0.8F;

        List<ECCBBarrierShatterPayload.Shard> broken = new ArrayList<>();
        while (!shatter.isEmpty() && Math.sqrt(shatter.getFirst().distSqr(worldPosition)) <= shatterReach)
        {
            BlockPos bp = shatter.removeFirst();
            BlockState bs = sl.getBlockState(bp);
            if (bs.is(ECBlocks.PRISMA_BARRIER))
            {
                sl.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                broken.add(new ECCBBarrierShatterPayload.Shard(bp, bs.getValue(PrismaPaneBlock.FACING)));
            }
        }

        setChanged();
        if (broken.isEmpty()) return;

        //shards and glass sound
        BlockPos first = broken.getFirst().pos();
        PacketDistributor.sendToPlayersNear(sl, null, first.getX(), first.getY(), first.getZ(), 128,
                new ECCBBarrierShatterPayload(broken));
        sl.playSound(null, first, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.8F, 0.8F + sl.random.nextFloat() * 0.4F);
    }

    //block entities in loaded chunks within 6 chunks
    public static List<BlockEntity> nearby(ServerLevel sl, BlockPos center)
    {
        List<BlockEntity> list = new ArrayList<>();
        ChunkPos cp = new ChunkPos(center);

        for (int x = cp.x - 6; x <= cp.x + 6; x++)
            for (int z = cp.z - 6; z <= cp.z + 6; z++)
            {
                LevelChunk chunk = sl.getChunkSource().getChunkNow(x, z);
                if (chunk != null)
                    list.addAll(chunk.getBlockEntities().values());
            }

        return list;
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
        ValueHelper.store("duration", Codec.INT, duration, tag);
        ValueHelper.store("lit_until", Codec.LONG, litUntil, tag);
        ValueHelper.store("solved", Codec.BOOL, solved, tag);
        ValueHelper.store("shatter", BlockPos.CODEC.listOf(), shatter, tag);
        ValueHelper.store("shatter_reach", Codec.FLOAT, shatterReach, tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        duration = ValueHelper.read("duration", Codec.INT, tag).orElse(100);
        litUntil = ValueHelper.read("lit_until", Codec.LONG, tag).orElse(0L);
        solved = ValueHelper.read("solved", Codec.BOOL, tag).orElse(false);
        shatter = new ArrayList<>(ValueHelper.read("shatter", BlockPos.CODEC.listOf(), tag).orElse(List.of()));
        shatterReach = ValueHelper.read("shatter_reach", Codec.FLOAT, tag).orElse(0F);
    }
}
