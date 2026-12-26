package com.wdiscute.echoes.perk.generic;

import com.wdiscute.echoes.registry.ECKeywords;
import com.wdiscute.echoes.perk.Keyword;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.registry.ECDamageTypes;
import net.minecraft.resources.ResourceKey;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.souls.SoulsAPI;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ExtraDamageConsumesSoulsPerk extends Perk
{
    @Override
    public ResourceKey<EchoDamageType> getDamageType(ItemStack weapon, PerkInstance instance)
    {
        return ECDamageTypes.SOUL;
    }

    @Override
    public float addDamage(@NotNull EchoDamage damage, PerkInstance instance)
    {
        if (damage.getPlayer() != null && SoulsAPI.hasEnoughSouls(damage.getPlayer(), instance.getCost()))
            return instance.getDamage();
        return 0;
    }

    @Override
    public void onHit(@NotNull EchoDamage damage, PerkInstance instance)
    {
        if (damage.getPlayer() != null)
            SoulsAPI.consumeSouls(damage.getPlayer(), instance.getCost());
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance instance)
    {
        return Component.translatable("echoes.perk.extra_damage_consumes_souls.title");
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.COST, Perk.DAMAGE);
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        return List.of(line("echoes.perk.extra_damage_consumes_souls.description", num(instance, Perk.COST), num(instance, Perk.DAMAGE), EchoDamageType.name(getDamageType(stack, instance))));
    }

    @Override
    public List<Keyword> getKeywords(ItemStack stack, PerkInstance instance)
    {
        return List.of(ECKeywords.SOUL_DAMAGE);
    }
}
