package com.wdiscute.echoes.perk.generic;

import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.souls.SoulReceive;
import com.wdiscute.echoes.timeless.TimelessHearts;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class SoulHeartPerk extends Perk
{
    //each whole soul heals 1 soul hp until the soul hearts are full
    @Override
    public void onSoulsReceived(SoulReceive receive, PerkInstance instance)
    {
        int heal = (int) Math.min(TimelessHearts.getMissingSoulHP(receive.player), receive.remaining);
        if (heal <= 0) return;

        receive.claim(heal);
        TimelessHearts.healSoulHP(receive.player, heal);
    }

    @Override
    public List<String> getIds()
    {
        return List.of();
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        return List.of(line("echoes.perk.soul_heart.description"));
    }
}
