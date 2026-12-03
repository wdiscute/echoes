package com.wdiscute.echoes.blocks.floater;

import com.wdiscute.echoes.registry.ECMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public class FloaterMenu extends AbstractContainerMenu
{
    public static final int FORWARD = 0;
    public static final int BACK = 1;
    public static final int LEFT = 2;
    public static final int RIGHT = 3;
    public static final int UP = 4;
    public static final int DOWN = 5;
    //shrink ids are the grow id + SHRINK
    public static final int SHRINK = 6;
    public static final int CONSUME = 12;
    public static final int RELEASE = 13;

    public final BlockPos pos;

    public FloaterMenu(int containerId, Inventory inv, RegistryFriendlyByteBuf buf)
    {
        this(containerId, buf.readBlockPos());
    }

    public FloaterMenu(int containerId, BlockPos pos)
    {
        super(ECMenus.FLOATER.get(), containerId);
        this.pos = pos;
    }

    @Override
    public boolean clickMenuButton(Player player, int id)
    {
        if (!(player.level().getBlockEntity(pos) instanceof FloaterBlockEntity fbe)) return false;

        //consume
        if (id == CONSUME)
        {
            fbe.consumeArea();
            return true;
        }

        //release
        if (id == RELEASE)
        {
            fbe.releaseBlocks();
            return true;
        }

        //shrink pulls the face back in, grow pushes it out
        int amount = 1;
        if (id >= SHRINK)
        {
            amount = -1;
            id -= SHRINK;
        }

        //relative to where the player is looking
        Direction forward = player.getDirection();
        Direction right = forward.getClockWise();

        if (id == FORWARD) moveFace(fbe, forward, amount);
        else if (id == BACK) moveFace(fbe, forward.getOpposite(), amount);
        else if (id == RIGHT) moveFace(fbe, right, amount);
        else if (id == LEFT) moveFace(fbe, right.getOpposite(), amount);
        else if (id == UP) moveFace(fbe, Direction.UP, amount);
        else if (id == DOWN) moveFace(fbe, Direction.DOWN, amount);

        fbe.sync();
        return true;
    }

    private void moveFace(FloaterBlockEntity fbe, Direction direction, int amount)
    {
        if (direction == Direction.EAST) fbe.maxX += amount;
        else if (direction == Direction.WEST) fbe.minX -= amount;
        else if (direction == Direction.UP) fbe.maxY += amount;
        else if (direction == Direction.DOWN) fbe.minY -= amount;
        else if (direction == Direction.SOUTH) fbe.maxZ += amount;
        else if (direction == Direction.NORTH) fbe.minZ -= amount;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index)
    {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player)
    {
        return player.level().getBlockEntity(pos) instanceof FloaterBlockEntity && player.distanceToSqr(pos.getCenter()) <= 64;
    }
}
