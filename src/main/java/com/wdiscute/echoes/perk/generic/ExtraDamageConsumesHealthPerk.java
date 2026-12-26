package com.wdiscute.echoes.perk.generic;

import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.timeless.TimelessData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ExtraDamageConsumesHealthPerk extends Perk
{
    @Override
    public float addDamage(@NotNull EchoDamage damage, PerkInstance instance)
    {
        return instance.getDamage();
    }

    @Override
    public void onHit(@NotNull EchoDamage damage, PerkInstance instance)
    {
        //health cost goes straight through, it can't be reduced
        Player player = damage.getPlayer();
        if (player != null)
            player.hurt(player.damageSources().source(ECDamageTypes.ECHO_NO_KNOCKBACK), instance.getCost());
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance instance)
    {
        return Component.translatable("echoes.perk.extra_damage_consumes_health.title");
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.COST, Perk.DAMAGE);
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        return List.of(line("echoes.perk.extra_damage_consumes_health.description", num(instance, Perk.COST), num(instance, Perk.DAMAGE), EchoDamageType.name(getDamageType(stack, instance))));
    }
}
