package com.wdiscute.echoes.timeless.type;

import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.TimelessManager;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public abstract class AnomalyTimelessType extends TimelessType
{
    //level the anomaly portal is in
    @Nullable
    public UUID parentInstance = null;

    //where players get sent back to in the parent level
    public BlockPos returnPos = BlockPos.ZERO;

    //non saved
    //depth of a level builder playtest
    public int playtestDepth = 0;

    @Override
    public final boolean isAnomaly()
    {
        return true;
    }

    @Override
    public int getDepth()
    {
        if (parentInstance == null) return playtestDepth;

        TimelessInstance parent = TimelessManager.getOrNull(ServerLifecycleHooks.getCurrentServer(), parentInstance);
        return parent == null ? 0 : parent.type.getDepth();
    }

    @Override
    public void saveAdditional(CompoundTag tag)
    {
        ValueHelper.store("return_pos", BlockPos.CODEC, returnPos, tag);

        if (parentInstance != null)
            ValueHelper.store("parent_instance", UUIDUtil.CODEC, parentInstance, tag);
    }

    @Override
    public void loadAdditional(CompoundTag tag)
    {
        returnPos = ValueHelper.read("return_pos", BlockPos.CODEC, tag).orElse(BlockPos.ZERO);
        parentInstance = ValueHelper.read("parent_instance", UUIDUtil.CODEC, tag).orElse(null);
    }
}
