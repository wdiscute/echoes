package com.wdiscute.echoes.blocks.floater;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.registry.ECBlockEntities;
import com.wdiscute.utils.TickableBlockEntity;
import com.wdiscute.utils.Utils;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class FloaterBlockEntity extends BlockEntity implements TickableBlockEntity
{
    public List<Utils.Duo<BlockPos, BlockState>> blocks = new ArrayList<>();

    //area bounds relative to the floater, inclusive
    public int minX = 0;
    public int minY = 1;
    public int minZ = 0;
    public int maxX = 0;
    public int maxY = 9;
    public int maxZ = 0;

    public int offset = Utils.r.nextInt(1000);

    public FloaterBlockEntity(BlockPos worldPosition, BlockState blockState)
    {
        super(ECBlockEntities.FLOATER.get(), worldPosition, blockState);
    }

    public BlockPos getAreaMin()
    {
        return new BlockPos(minX, minY, minZ);
    }

    public BlockPos getAreaMax()
    {
        return new BlockPos(maxX, maxY, maxZ);
    }

    public void consumeArea()
    {
        BlockPos min = getAreaMin();
        BlockPos max = getAreaMax();

        for (BlockPos pos : BlockPos.betweenClosed(min, max))
        {
            BlockPos worldPos = getBlockPos().offset(pos);
            BlockState state = level.getBlockState(worldPos);

            //skip itself, air and other floaters
            if (pos.equals(BlockPos.ZERO)) continue;
            if (state.isAir()) continue;
            if (level.getBlockEntity(worldPos) instanceof FloaterBlockEntity) continue;

            blocks.add(new Utils.Duo<>(pos.immutable(), state));

            level.setBlock(worldPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }

        sync();
    }

    public void releaseBlocks()
    {
        for (var entry : blocks)
        {
            BlockPos worldPos = getBlockPos().offset(entry.first());

            //dont overwrite other floaters
            if (level.getBlockEntity(worldPos) instanceof FloaterBlockEntity) continue;

            level.setBlock(worldPos, entry.second(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }

        blocks.clear();
        sync();
    }

    public void sync()
    {
        minX = Mth.clamp(minX, -32, maxX);
        minY = Mth.clamp(minY, -32, maxY);
        minZ = Mth.clamp(minZ, -32, maxZ);
        maxX = Mth.clamp(maxX, minX, 32);
        maxY = Mth.clamp(maxY, minY, 32);
        maxZ = Mth.clamp(maxZ, minZ, 32);

        setChanged();
        level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public void tick(Level level, BlockPos pos, BlockState state)
    {
        TickableBlockEntity.super.tick(level, pos, state);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket()
    {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries)
    {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        ValueHelper.store("blocks", Utils.Duo.codec(BlockPos.CODEC, BlockState.CODEC).listOf(), blocks, tag);
        ValueHelper.store("min_x", Codec.INT, minX, tag);
        ValueHelper.store("min_y", Codec.INT, minY, tag);
        ValueHelper.store("min_z", Codec.INT, minZ, tag);
        ValueHelper.store("max_x", Codec.INT, maxX, tag);
        ValueHelper.store("max_y", Codec.INT, maxY, tag);
        ValueHelper.store("max_z", Codec.INT, maxZ, tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        blocks = new ArrayList<>(ValueHelper.read("blocks", Utils.Duo.codec(BlockPos.CODEC, BlockState.CODEC).listOf(), tag).orElse(List.of()));
        minX = ValueHelper.read("min_x", Codec.INT, tag).orElse(0);
        minY = ValueHelper.read("min_y", Codec.INT, tag).orElse(1);
        minZ = ValueHelper.read("min_z", Codec.INT, tag).orElse(0);
        maxX = ValueHelper.read("max_x", Codec.INT, tag).orElse(0);
        maxY = ValueHelper.read("max_y", Codec.INT, tag).orElse(9);
        maxZ = ValueHelper.read("max_z", Codec.INT, tag).orElse(0);
    }
}
