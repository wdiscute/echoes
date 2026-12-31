package com.wdiscute.echoes.item.buildingstick;

import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECMenus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

public class BuildingStickMenu extends AbstractContainerMenu
{
    public static final int SIZE_UP = 10;
    public static final int SIZE_DOWN = 11;
    public static final int NEXT_FACE = 12;

    public final Player player;
    public final SimpleContainer blocks = new SimpleContainer(1 + BuildingStickSettings.ROWS * 2);

    public BuildingStickMenu(int containerId, Inventory inv, RegistryFriendlyByteBuf buf)
    {
        this(containerId, inv);
    }

    public BuildingStickMenu(int containerId, Inventory inv)
    {
        super(ECMenus.BUILDING_STICK.get(), containerId);
        this.player = inv.player;

        //stick blocks
        BuildingStickSettings settings = getSettings();
        blocks.setItem(0, new ItemStack(settings.block()));
        for (int i = 0; i < settings.from().size(); i++)
        {
            blocks.setItem(1 + i, new ItemStack(settings.from().get(i)));
            blocks.setItem(1 + BuildingStickSettings.ROWS + i, new ItemStack(settings.to().get(i)));
        }

        //placed block
        addSlot(new BlockSlot(0, 80, 74, false));

        //swap rows, two columns of 5
        for (int i = 0; i < BuildingStickSettings.ROWS; i++)
        {
            addSlot(new BlockSlot(1 + i, 20 + i / 5 * 84, 38 + i % 5 * 18, true));
            addSlot(new BlockSlot(1 + BuildingStickSettings.ROWS + i, 56 + i / 5 * 84, 38 + i % 5 * 18, true));
        }

        //inventory
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 142 + row * 18));

        //hotbar
        for (int col = 0; col < 9; col++)
            addSlot(new Slot(inv, col, 8 + col * 18, 200));
    }

    public BuildingStickSettings getSettings()
    {
        return BuildingStickItem.getSettings(player.getMainHandItem());
    }

    private void setSettings(BuildingStickSettings settings)
    {
        player.getMainHandItem().set(ECDataComponents.BUILDING_STICK.get(), settings);
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player)
    {
        //block slots copy the carried block
        if (slotId >= 0 && slotId <= BuildingStickSettings.ROWS * 2)
        {
            if (clickType != ClickType.PICKUP) return;

            ItemStack carried = getCarried();
            if (carried.isEmpty())
                slots.get(slotId).set(ItemStack.EMPTY);
            else if (carried.getItem() instanceof BlockItem)
                slots.get(slotId).set(carried.copyWithCount(1));

            saveBlocks();
            return;
        }

        super.clicked(slotId, button, clickType, player);
    }

    private void saveBlocks()
    {
        BuildingStickSettings settings = getSettings();
        List<Block> from = new ArrayList<>();
        List<Block> to = new ArrayList<>();
        for (int i = 0; i < BuildingStickSettings.ROWS; i++)
        {
            from.add(Block.byItem(blocks.getItem(1 + i).getItem()));
            to.add(Block.byItem(blocks.getItem(1 + BuildingStickSettings.ROWS + i).getItem()));
        }

        setSettings(new BuildingStickSettings(settings.mode(), settings.size(), settings.face(), Block.byItem(blocks.getItem(0).getItem()), from, to));
    }

    @Override
    public boolean clickMenuButton(Player player, int id)
    {
        BuildingStickSettings settings = getSettings();
        int size = settings.size();
        BuildingStickSettings.Face face = settings.face();

        //size
        if (id == SIZE_UP)
            size = Math.min(size + 1, BuildingStickSettings.MAX_SIZE);
        else if (id == SIZE_DOWN)
            size = Math.max(size - 1, 1);

        //face
        else if (id == NEXT_FACE)
            face = face.next();
        else
            return false;

        setSettings(new BuildingStickSettings(settings.mode(), size, face, settings.block(), settings.from(), settings.to()));
        return true;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot)
    {
        return slot.container != blocks;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index)
    {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player)
    {
        return player.getMainHandItem().getItem() instanceof BuildingStickItem;
    }

    private class BlockSlot extends Slot
    {
        final boolean swap;

        public BlockSlot(int index, int x, int y, boolean swap)
        {
            super(blocks, index, x, y);
            this.swap = swap;
        }

        @Override
        public boolean isActive()
        {
            //swap rows only in swap mode, placed block in the ones that use it
            if (swap) return getSettings().mode() == BuildingStickSettings.Mode.SWAP;
            return getSettings().mode().usesBlock();
        }

        @Override
        public boolean mayPickup(Player player)
        {
            return false;
        }
    }
}
