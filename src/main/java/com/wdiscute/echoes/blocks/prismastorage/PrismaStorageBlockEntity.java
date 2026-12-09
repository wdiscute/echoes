package com.wdiscute.echoes.blocks.prismastorage;

import com.wdiscute.echoes.registry.ECBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PrismaStorageBlockEntity extends BlockEntity implements LidBlockEntity
{
    private final ChestLidController lidController = new ChestLidController();

    private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter()
    {
        @Override
        protected void onOpen(Level level, BlockPos pos, BlockState state)
        {
            level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.ENDER_CHEST_OPEN, SoundSource.BLOCKS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
            level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, level.random.nextFloat() * 0.2F + 1.4F);
        }

        @Override
        protected void onClose(Level level, BlockPos pos, BlockState state)
        {
            level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.ENDER_CHEST_CLOSE, SoundSource.BLOCKS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
        }

        //tells clients how many are looking inside to open or close the lid
        @Override
        protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int count, int openCount)
        {
            level.blockEvent(worldPosition, state.getBlock(), 1, openCount);
        }

        @Override
        protected boolean isOwnContainer(Player player)
        {
            return player.containerMenu instanceof ChestMenu menu
                   && menu.getContainer() instanceof PrismaStorageContainer container
                   && container.isActiveChest(PrismaStorageBlockEntity.this);
        }
    };

    public PrismaStorageBlockEntity(BlockPos pos, BlockState blockState)
    {
        super(ECBlockEntities.PRISMA_STORAGE.get(), pos, blockState);
    }

    public static void lidAnimateTick(Level level, BlockPos pos, BlockState state, PrismaStorageBlockEntity chest)
    {
        chest.lidController.tickLid();
    }

    @Override
    public boolean triggerEvent(int id, int type)
    {
        if (id == 1)
        {
            lidController.shouldBeOpen(type > 0);
            return true;
        }

        return super.triggerEvent(id, type);
    }

    public void startOpen(Player player)
    {
        if (!remove && !player.isSpectator())
            openersCounter.incrementOpeners(player, getLevel(), getBlockPos(), getBlockState());
    }

    public void stopOpen(Player player)
    {
        if (!remove && !player.isSpectator())
            openersCounter.decrementOpeners(player, getLevel(), getBlockPos(), getBlockState());
    }

    public void recheckOpen()
    {
        if (!remove)
            openersCounter.recheckOpeners(getLevel(), getBlockPos(), getBlockState());
    }

    @Override
    public float getOpenNess(float partialTicks)
    {
        return lidController.getOpenness(partialTicks);
    }
}
