package com.wdiscute.echoes.perk.unique;

import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class EchoBladePerk extends Perk
{
    public static final String ECHO_DAMAGE = "echo_damage";
    public static final String PRISMA_DAMAGE = "prisma_damage";

    public static final String ECHO_EXTRA_DAMAGE = "echo_extra_damage";
    public static final String ECHO_SOULS_COST = "echo_souls_cost";

    public static final String PRISMA_SOULS_PERCENTAGE = "prisma_souls_percentage";
    public static final String PRISMA_SOULS_FLAT = "prisma_souls_flat";


    @Override
    public List<String> getIds()
    {
        return List.of(ECHO_DAMAGE, PRISMA_DAMAGE, ECHO_EXTRA_DAMAGE, ECHO_SOULS_COST, PRISMA_SOULS_PERCENTAGE, PRISMA_SOULS_FLAT);
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance value)
    {
        return Component.literal("A Timeless Fight");
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        if (stack.getOrDefault(ECDataComponents.IS_PRISMA_BLADE, false))
            return List.of(Component.literal("[Use] to become the Echo Blade"));

        return List.of(Component.literal("[Use] to become the Prisma Blade"));
    }
}
