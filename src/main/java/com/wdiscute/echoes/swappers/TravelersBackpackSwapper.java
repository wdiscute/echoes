package com.wdiscute.echoes.swappers;

import com.tiviacz.travelersbackpack.capability.AttachmentUtils;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

public class TravelersBackpackSwapper extends Swapper
{
    @Override
    public void handle(Player player, Map<ResourceLocation, MaybeStack> inventoryToStore, Map<ResourceLocation, MaybeStack> storedInventory)
    {
        ResourceLocation key = Utils.rl("travelersbackpack", "back");

        AttachmentUtils.getAttachment(player).ifPresent(o ->
        {
            //store worn backpack
            if (o.hasBackpack())
            {
                inventoryToStore.put(key, new MaybeStack(o.getBackpack().copy()));
                o.remove();
            }

            //equip stored backpack
            ItemStack stored = storedInventory.getOrDefault(key, MaybeStack.EMPTY).toStack();
            if (!stored.isEmpty())
                o.equipBackpack(stored);
        });
    }
}
