package com.wdiscute.echoes.blocks.prismastorage;

import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.utils.MaybeStack;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;

import java.util.List;

public class PrismaStorageContainer extends SimpleContainer
{
    public static final int SIZE = 27;

    private final Player owner;
    private final PrismaStorageBlockEntity activeChest;

    public PrismaStorageContainer(Player owner, PrismaStorageBlockEntity activeChest)
    {
        super(SIZE);
        this.owner = owner;
        this.activeChest = activeChest;

        List<MaybeStack> stored = owner.getData(ECDataAttachments.PRISMA_STORAGE);
        for (int i = 0; i < Math.min(SIZE, stored.size()); i++)
            getItems().set(i, stored.get(i).toStack());
    }

    public boolean isActiveChest(PrismaStorageBlockEntity chest)
    {
        return activeChest == chest;
    }

    //writes the items back to the player's attachment
    @Override
    public void setChanged()
    {
        super.setChanged();
        owner.setData(ECDataAttachments.PRISMA_STORAGE, getItems().stream().map(MaybeStack::new).toList());
    }

    @Override
    public boolean stillValid(Player player)
    {
        if (!Container.stillValidBlockEntity(activeChest, player))
            return false;

        return super.stillValid(player);
    }

    @Override
    public void startOpen(Player player)
    {
        activeChest.startOpen(player);
        super.startOpen(player);
    }

    @Override
    public void stopOpen(Player player)
    {
        activeChest.stopOpen(player);
        super.stopOpen(player);
        setChanged();
    }
}
