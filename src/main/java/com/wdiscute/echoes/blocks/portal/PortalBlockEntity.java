package com.wdiscute.echoes.blocks.portal;

import com.wdiscute.echoes.entity.misc.portal.TimelessPortalEntity;
import com.wdiscute.echoes.registry.ECBlockEntities;
import com.wdiscute.echoes.registry.ECTriggers;
import com.wdiscute.utils.TickableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PortalBlockEntity extends BlockEntity implements TickableBlockEntity
{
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

        if (!state.getValue(PortalBlock.STATE).equals(PortalBlock.State.OPEN)) return;

        if (!sl.areEntitiesLoaded(ChunkPos.asLong(pos))) return;

        if (TimelessPortalEntity.getAt(sl, pos) == null)
            TimelessPortalEntity.spawnForBlock(sl, pos, state.getValue(PortalBlock.FACING).toYRot());
    }
}
