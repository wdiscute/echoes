package com.wdiscute.echoes.perk.generic;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class FlatIncreaseDamageTakenPerk extends Perk
{
    @Override
    public void reduceDamage(@NotNull EchoDamage damage, PerkInstance instance)
    {
        //drawback perk, makes every hit taken hurt a bit more
        damage.increase(instance.getValue());
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.VALUE);
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance value)
    {
        return List.of(line("echoes.perk.flat_increase_damage_taken.description", "+" + Echoes.FORMAT.format(value.getValue())));
    }
}
