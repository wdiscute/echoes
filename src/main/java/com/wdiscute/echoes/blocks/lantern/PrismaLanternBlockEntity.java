package com.wdiscute.echoes.blocks.lantern;

import com.wdiscute.echoes.registry.ECBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PrismaLanternBlockEntity extends BlockEntity
{
    public PrismaLanternBlockEntity(BlockPos worldPosition, BlockState blockState)
    {
        super(ECBlockEntities.PRISMA_LANTERN.get(), worldPosition, blockState);
    }
}
