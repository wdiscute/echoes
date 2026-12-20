package com.wdiscute.echoes.swappers;

import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import lain.mods.cos.api.CosArmorAPI;
import lain.mods.cos.api.inventory.CAStacksBase;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

public class CosmeticArmorSwapper extends Swapper
{
    @Override
    public void handle(Player player, Map<ResourceLocation, MaybeStack> inventoryToStore, Map<ResourceLocation, MaybeStack> storedInventory)
    {
        CAStacksBase stacks = CosArmorAPI.getCAStacks(player.getUUID());

        for (int i = 0; i < stacks.getSlots(); i++)
        {
            ResourceLocation key = Utils.rl("cosmeticarmorreworked", "" + i);

            //store what is currently equipped
            ItemStack current = stacks.getStackInSlot(i);
            if (!current.isEmpty())
                inventoryToStore.put(key, new MaybeStack(current));

            //load what was stored
            stacks.setStackInSlot(i, storedInventory.getOrDefault(key, MaybeStack.EMPTY).toStack());
        }
    }
}
