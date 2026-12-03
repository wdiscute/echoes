package com.wdiscute.echoes.blocks.marker;

import com.wdiscute.echoes.registry.ECMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class TimelessMarkerMenu extends AbstractContainerMenu
{
    public final BlockPos pos;

    public TimelessMarkerMenu(int containerId, Inventory inv, RegistryFriendlyByteBuf buf)
    {
        this(containerId, buf.readBlockPos());
    }

    public TimelessMarkerMenu(int containerId, BlockPos pos)
    {
        super(ECMenus.TIMELESS_MARKER.get(), containerId);
        this.pos = pos;
    }

    @Override
    public boolean clickMenuButton(Player player, int id)
    {
        //button id is the type ordinal
        if (id < 0 || id >= TimelessMarkerBlock.Type.values().length) return false;

        BlockState state = player.level().getBlockState(pos);
        if (!state.hasProperty(TimelessMarkerBlock.TYPE)) return false;

        player.level().setBlockAndUpdate(pos, state.setValue(TimelessMarkerBlock.TYPE, TimelessMarkerBlock.Type.values()[id]));
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index)
    {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player)
    {
        return player.level().getBlockEntity(pos) instanceof TimelessMarkerBlockEntity && player.distanceToSqr(pos.getCenter()) <= 64;
    }
}
