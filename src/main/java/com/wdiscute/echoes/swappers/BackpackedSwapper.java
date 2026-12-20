package com.wdiscute.echoes.swappers;

import com.mrcrayfish.backpacked.BackpackHelper;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

public class BackpackedSwapper extends Swapper
{
    @Override
    public void handle(Player player, Map<ResourceLocation, MaybeStack> inventoryToStore, Map<ResourceLocation, MaybeStack> storedInventory)
    {
        NonNullList<ItemStack> backpacks = BackpackHelper.removeAllBackpacks(player);

        for (int i = 0; i < backpacks.size(); i++)
        {
            ResourceLocation key = Utils.rl("backpacked", "" + i);

            //store worn backpack
            ItemStack current = backpacks.get(i);
            if (!current.isEmpty())
                inventoryToStore.put(key, new MaybeStack(current));

            //equip stored backpack
            ItemStack stored = storedInventory.getOrDefault(key, MaybeStack.EMPTY).toStack();
            if (!stored.isEmpty())
                BackpackHelper.setBackpackStack(player, stored, i);
        }
    }
}
