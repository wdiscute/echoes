package com.wdiscute.echoes.blocks.lantern;

import com.wdiscute.echoes.registry.ECBlockEntities;
import com.wdiscute.echoes.souls.SoulsAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class EmptySoulLanternBlockEntity extends BlockEntity
{
    //souls still inside
    public int pendingSouls = 0;

    //ticks until the next soul comes out
    public int cooldown = 0;

    public EmptySoulLanternBlockEntity(BlockPos worldPosition, BlockState blockState)
    {
        super(ECBlockEntities.EMPTY_SOUL_LANTERN.get(), worldPosition, blockState);
    }

    public static void serverTick(ServerLevel sl, BlockPos pos, EmptySoulLanternBlockEntity be)
    {
        if (be.pendingSouls <= 0) return;

        if (be.cooldown > 0)
        {
            be.cooldown--;
            return;
        }

        //one soul from the middle of the lantern
        SoulsAPI.spawnSouls(sl, Vec3.atBottomCenterOf(pos).add(0, 0.25, 0), 1);
        be.pendingSouls--;
        be.cooldown = 8;
        be.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        tag.putInt("pending_souls", pendingSouls);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        pendingSouls = tag.getInt("pending_souls");
    }
}
