package com.wdiscute.echoes.damage;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class LacerateConsume
{
    public final Player killer;
    public final LivingEntity entity;
    public final int stacks;

    //stacks nobody claimed yet
    public int remaining;

    //weapon whose perk is currently being asked
    public ItemStack weapon = ItemStack.EMPTY;

    public LacerateConsume(Player killer, LivingEntity entity, int stacks)
    {
        this.killer = killer;
        this.entity = entity;
        this.stacks = stacks;
        this.remaining = stacks;
    }

    //takes up to amount stacks, returns how many were actually taken
    public int claim(int amount)
    {
        int claimed = Math.max(0, Math.min(amount, remaining));
        remaining -= claimed;
        return claimed;
    }
}
