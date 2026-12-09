package com.wdiscute.echoes.perk.unique;

import com.wdiscute.echoes.registry.ECKeywords;
import com.wdiscute.echoes.perk.Keyword;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.registry.ECDamageTypes;
import net.minecraft.resources.ResourceKey;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class RamattraPerk extends Perk
{
    @Override
    public ResourceKey<EchoDamageType> getDamageType(ItemStack weapon, PerkInstance instance)
    {
        return ECDamageTypes.SOUL;
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance instance)
    {
        return Component.translatable("echoes.perk.ramattra.title");
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        return List.of(line("echoes.perk.ramattra.description", Echoes.FORMAT.format(instance.getDamage()), EchoDamageType.name(getDamageType(stack, instance))));
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.DAMAGE);
    }

    @Override
    public List<Keyword> getKeywords(ItemStack stack, PerkInstance instance)
    {
        return List.of(ECKeywords.SOUL_DAMAGE);
    }
}
