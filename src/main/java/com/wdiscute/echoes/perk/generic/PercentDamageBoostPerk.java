package com.wdiscute.echoes.perk.generic;

import com.wdiscute.echoes.registry.ECPerkTags;
import com.wdiscute.echoes.perk.PerkTag;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.perk.SimplePerk;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class PercentDamageBoostPerk extends SimplePerk
{
    private final ResourceKey<EchoDamageType> type;

    public PercentDamageBoostPerk(ResourceKey<EchoDamageType> type)
    {
        this.type = type;
    }

    @Override
    public ResourceKey<EchoDamageType> getDamageType(ItemStack weapon, PerkInstance instance)
    {
        return type;
    }

    @Override
    public void boostDamage(@NotNull EchoDamage damage, PerkInstance instance)
    {
        //value is a percentage, 10 = +10% of this type, negative values lower it
        damage.amounts.computeIfPresent(type, (k, v) -> v * (1 + instance.getValue() / 100));
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.VALUE);
    }

    @Override
    public List<MutableComponent> getTooltip(ItemStack stack, PerkInstance value)
    {
        String sign = value.getValue() < 0 ? "" : "+";
        return List.of(damageLine(stack, value, sign + Echoes.FORMAT.format(value.getValue()) + "%", " damage"));
    }

    @Override
    public List<PerkTag> getTags(ItemStack stack, PerkInstance instance)
    {
        return List.of(ECPerkTags.damage(type));
    }
}
