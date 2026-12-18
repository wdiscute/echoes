package com.wdiscute.echoes.souls;

import net.minecraft.world.entity.player.Player;

public class SoulReceive
{
    public final Player player;
    public final float amount;

    //souls nobody claimed yet, the rest goes to the player's souls
    public float remaining;

    public SoulReceive(Player player, float amount)
    {
        this.player = player;
        this.amount = amount;
        this.remaining = amount;
    }

    //takes up to amount souls, returns how many were actually taken
    public float claim(float amount)
    {
        float claimed = Math.max(0, Math.min(amount, remaining));
        remaining -= claimed;
        return claimed;
    }
}
