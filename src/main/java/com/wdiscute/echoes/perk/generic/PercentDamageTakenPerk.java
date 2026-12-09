package com.wdiscute.echoes.perk.generic;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.perk.Keyword;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECKeywords;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class PercentDamageTakenPerk extends Perk
{
    private final ResourceKey<EchoDamageType> type;

    public PercentDamageTakenPerk(ResourceKey<EchoDamageType> type)
    {
        this.type = type;
    }

    @Override
    public void reduceDamage(@NotNull EchoDamage damage, PerkInstance instance)
    {
        //value is a percentage, 10 = +10% of this type taken, negative values lower it
        damage.amounts.computeIfPresent(type, (k, v) -> v * (1 + instance.getValue() / 100));
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.VALUE);
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance value)
    {
        String sign = value.getValue() < 0 ? "" : "+";
        return List.of(Component.empty()
                .append(line("%s ", sign + Echoes.FORMAT.format(value.getValue()) + "%"))
                .append(EchoDamageType.name(type))
                .append(" damage taken"));
    }

    @Override
    public List<Keyword> getKeywords(ItemStack stack, PerkInstance instance)
    {
        return ECKeywords.forDamage(type);
    }
}
