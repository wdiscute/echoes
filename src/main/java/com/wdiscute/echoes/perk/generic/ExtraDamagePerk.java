package com.wdiscute.echoes.perk.generic;

import com.wdiscute.echoes.registry.ECPerkTags;
import com.wdiscute.echoes.perk.PerkTag;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.registry.ECDamageTypes;
import net.minecraft.resources.ResourceKey;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.perk.SimplePerk;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ExtraDamagePerk extends SimplePerk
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
    public List<MutableComponent> getTooltip(ItemStack stack, PerkInstance value)
    {
        return List.of(damageLine(stack, value, "+" + Echoes.FORMAT.format(value.getDamage()), " damage"));
    }

    @Override
    public List<PerkTag> getTags(ItemStack stack, PerkInstance instance)
    {
        return List.of(ECPerkTags.damage(type));
    }
}
