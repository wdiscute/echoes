package com.wdiscute.echoes.mixin;

import com.wdiscute.echoes.ECConfig;
import com.wdiscute.echoes.Echoes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(CraftingMenu.class)
public abstract class CraftingMenuMixin
{
    @ModifyVariable(method = "slotChangedCraftingGrid", ordinal = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/ResultContainer;setItem(ILnet/minecraft/world/item/ItemStack;)V"))
    private static ItemStack echoes$slotChangedCraftingGrid(ItemStack stack, AbstractContainerMenu menu, Level level, Player player)
    {
        if (ECConfig.ALLOW_CRAFTING.get()) return stack;
        if (!level.dimension().equals(Echoes.TIMELESS)) return stack;
        if (player.hasInfiniteMaterials()) return stack;

        //no crafting result in the timeless
        return ItemStack.EMPTY;
    }
}
