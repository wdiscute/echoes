package com.wdiscute.echoes.blocks.lantern;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.SculkAura;
import com.wdiscute.echoes.registry.ECBlockEntities;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.TimelessManager;
import com.wdiscute.echoes.timeless.type.HubTimelessType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SculkLanternBlockEntity extends BlockEntity implements SculkAura
{
    public SculkLanternBlockEntity(BlockPos worldPosition, BlockState blockState)
    {
        super(ECBlockEntities.SCULK_LANTERN.get(), worldPosition, blockState);
    }

    public static void serverTick(ServerLevel sl, BlockPos pos, SculkLanternBlockEntity be)
    {
        if (!sl.dimension().equals(Echoes.TIMELESS)) return;

        TimelessInstance instance = TimelessManager.getAt(sl.getServer(), pos);
        if (instance == null) return;
        if (instance.type instanceof HubTimelessType) return;

        //grows and shrinks with the closing sequence
        instance.aura.submitAura(sl, pos.getCenter(), be.getSculkAura() + instance.aura.heartAuraBoost);
    }

    @Override
    public float getSculkAura()
    {
        return 3;
    }
}
