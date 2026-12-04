package com.wdiscute.echoes.blocks.portal;

import com.wdiscute.echoes.registry.ECBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

//holds no logic, the portal entity above an open portal block does the teleporting, loot and effects
public class PortalBlockEntity extends BlockEntity
{
    public PortalBlockEntity(BlockPos worldPosition, BlockState blockState)
    {
        super(ECBlockEntities.PORTAL.get(), worldPosition, blockState);
    }
}
