package com.wdiscute.echoes.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class BlacksmithLayout
{
    public static final int SLOT = 18;
    public static final int MAX_COLUMNS = 3;
    public static final int ARROW_WIDTH = 24;
    public static final int ARROW_HEIGHT = 17;
    public static final int PLUS_SIZE = 13;

    public final boolean isUpgrade;
    public final int columns;
    public final int rows;
    //extra space left of every slot so stack counts over 64 don't run into the neighbour
    public final int countSpace;
    //distance between two cost slots
    public final int step;

    public final int height;
    public final int centerY;
    public final int upgradeFromX;
    public final int plusX;
    public final int costX;
    public final int arrowX;
    public final int outputX;
    public final int width;

    public BlacksmithLayout(boolean isUpgrade, int costSize, int countSpace)
    {
        this.isUpgrade = isUpgrade;
        this.columns = Math.max(1, Math.min(MAX_COLUMNS, costSize));
        this.rows = Math.max(1, (costSize + MAX_COLUMNS - 1) / MAX_COLUMNS);
        this.countSpace = countSpace;
        this.step = SLOT + countSpace;

        this.height = rows * SLOT;
        this.centerY = (height - SLOT) / 2;

        //upgrades have the item being upgraded and a plus sign first
        this.upgradeFromX = countSpace;
        this.plusX = upgradeFromX + SLOT + 2;
        this.costX = isUpgrade ? plusX + PLUS_SIZE + 2 + countSpace : countSpace;
        this.arrowX = costX + columns * step - countSpace + 4;
        this.outputX = arrowX + ARROW_WIDTH + 4 + countSpace;
        this.width = outputX + SLOT;
    }

    public int getCostX(int index)
    {
        return costX + (index % columns) * step;
    }

    public int getCostY(int index)
    {
        return (index / columns) * SLOT;
    }

    //one layout per recipe, sized to its own cost list (emi)
    public static BlacksmithLayout of(BlacksmithDisplay display)
    {
        return new BlacksmithLayout(display.upgradeFrom != null, display.cost.size(), getCountSpace(List.of(display)));
    }

    //one layout for a whole category, sized to fit every recipe in it (jei)
    public static BlacksmithLayout of(boolean isUpgrade, List<BlacksmithDisplay> displays)
    {
        return new BlacksmithLayout(isUpgrade, BlacksmithDisplay.getMaxCostSize(displays), getCountSpace(displays));
    }

    private static int getCountSpace(List<BlacksmithDisplay> displays)
    {
        int widest = 0;

        for (BlacksmithDisplay display : displays)
        {
            widest = Math.max(widest, getCountWidth(display.output));
            if (display.upgradeFrom != null)
                widest = Math.max(widest, getCountWidth(display.upgradeFrom));
            for (ItemStack stack : display.cost)
                widest = Math.max(widest, getCountWidth(stack));
        }

        //counts are right aligned inside the slot, so up to two digits fit without spilling out
        Font font = Minecraft.getInstance().font;
        int fits = font.width("64");
        return widest > fits ? widest - fits + 2 : 0;
    }

    private static int getCountWidth(ItemStack stack)
    {
        if (stack.getCount() <= 1) return 0;
        return Minecraft.getInstance().font.width(String.valueOf(stack.getCount()));
    }
}
