package com.wdiscute.echoes.perk.generic;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECKeywords;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class ExtraPercentageSoulsPerk extends Perk
{
    @Override
    public float addPercentSouls(Player player, ItemStack weapon, LivingEntity entityKilled, PerkInstance instance, float currentSouls)
    {
        return instance.getValue();
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.VALUE);
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        //value is added on top of 1x souls, 0.5 => +50%, -0.3 => -30%
        float value = instance.getValue();
        if (value == 0)
            return List.of();

        String sign = value < 0 ? "" : "+";
        return List.of(line("%s ", sign + Echoes.FORMAT.format(value * 100) + "%")
                .append(ECKeywords.SOULS.name())
                .append(" gathered"));
    }
}
