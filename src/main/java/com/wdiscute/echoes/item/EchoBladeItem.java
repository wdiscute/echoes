package com.wdiscute.echoes.item;

import com.wdiscute.echoes.registry.ECDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class EchoBladeItem extends TimelessWeaponItem
{
    public EchoBladeItem(Properties properties, float speed)
    {
        super(properties, speed);
    }

    @Override
    public Component getName(ItemStack itemStack)
    {
        Component prisma = Component.translatable("item.echoes.prisma_blade");
        if (itemStack.getOrDefault(ECDataComponents.IS_PRISMA_BLADE, false))
            return prisma;
        else
            return Component.translatable(this.getDescriptionId(itemStack));
    }
}
