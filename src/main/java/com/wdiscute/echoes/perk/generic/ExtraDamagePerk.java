package com.wdiscute.echoes.perk.generic;

import com.wdiscute.echoes.registry.ECKeywords;
import com.wdiscute.echoes.perk.Keyword;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.registry.ECDamageTypes;
import net.minecraft.resources.ResourceKey;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ExtraDamagePerk extends Perk
{
    private final ResourceKey<EchoDamageType> type;

    public ExtraDamagePerk(ResourceKey<EchoDamageType> type)
    {
        this.type = type;
    }

    @Override
    public ResourceKey<EchoDamageType> getDamageType(ItemStack weapon, PerkInstance instance)
    {
        return type;
    }

    @Override
    public float addDamage(@NotNull EchoDamage damage, PerkInstance instance)
    {
        return instance.getDamage();
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.DAMAGE);
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance value)
    {
        return List.of(line("echoes.perk.extra_damage.description", "+" + Echoes.FORMAT.format(value.getDamage()), EchoDamageType.name(getDamageType(stack, value))));
    }

    @Override
    public List<Keyword> getKeywords(ItemStack stack, PerkInstance instance)
    {
        return ECKeywords.forDamage(type);
    }
}
