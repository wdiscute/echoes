package com.wdiscute.echoes.blocks.prismastorage;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.Nullable;

public class PrismaStorageContainer extends SimpleContainer implements INBTSerializable<CompoundTag>
{
    @Nullable
    private PrismaStorageBlockEntity activeChest;

    public PrismaStorageContainer()
    {
        super(27);
    }

    public void setActiveChest(PrismaStorageBlockEntity chest)
    {
        activeChest = chest;
    }

    public boolean isActiveChest(PrismaStorageBlockEntity chest)
    {
        return activeChest == chest;
    }

    @Override
    public boolean stillValid(Player player)
    {
        if (activeChest != null && !Container.stillValidBlockEntity(activeChest, player))
            return false;

        return super.stillValid(player);
    }

    @Override
    public void startOpen(Player player)
    {
        if (activeChest != null)
            activeChest.startOpen(player);

        super.startOpen(player);
    }

    @Override
    public void stopOpen(Player player)
    {
        if (activeChest != null)
            activeChest.stopOpen(player);

        super.stopOpen(player);
        activeChest = null;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider)
    {
        return ContainerHelper.saveAllItems(new CompoundTag(), getItems(), provider);
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag)
    {
        ContainerHelper.loadAllItems(tag, getItems(), provider);
    }
}
