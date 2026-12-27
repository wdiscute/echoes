package com.wdiscute.echoes.blocks.prismablock;

import com.wdiscute.echoes.registry.ECBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PrismaBlockEntity extends BlockEntity
{
    public PrismaBlockEntity(BlockPos worldPosition, BlockState blockState)
    {
        super(ECBlockEntities.PRISMA_BLOCK.get(), worldPosition, blockState);
    }
}
