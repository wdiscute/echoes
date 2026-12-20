package com.wdiscute.echoes.swappers;

import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.AccessoriesContainer;
import io.wispforest.accessories.impl.ExpandedSimpleContainer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

public class AccessoriesSwapper extends Swapper
{
    @Override
    public void handle(Player player, Map<ResourceLocation, MaybeStack> inventoryToStore, Map<ResourceLocation, MaybeStack> storedInventory)
    {
        AccessoriesCapability.getOptionally(player).ifPresent(o ->
        {
            for (Map.Entry<String, AccessoriesContainer> entry : o.getContainers().entrySet())
            {
                String slotId = entry.getKey();
                AccessoriesContainer container = entry.getValue();

                swap(slotId, false, container.getAccessories(), inventoryToStore, storedInventory);
                swap(slotId, true, container.getCosmeticAccessories(), inventoryToStore, storedInventory);
                container.markChanged();
            }
        });
    }

    private static void swap(String slotId, boolean cosmetic, ExpandedSimpleContainer stacks, Map<ResourceLocation, MaybeStack> inventoryToStore, Map<ResourceLocation, MaybeStack> storedInventory)
    {
        for (int i = 0; i < stacks.getContainerSize(); i++)
        {
            ResourceLocation key = Utils.rl("accessories", slotId.replace(":", "/") +(cosmetic ? "/cosmetic/" : "/") + i);

            //store what is currently equipped
            ItemStack current = stacks.getItem(i);
            if (!current.isEmpty())
                inventoryToStore.put(key, new MaybeStack(current));

            //load what was stored
            stacks.setItem(i, storedInventory.getOrDefault(key, MaybeStack.EMPTY).toStack());
        }
    }
}
