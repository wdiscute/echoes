package com.wdiscute.echoes.perk.generic;

import com.wdiscute.echoes.damage.EchoDamage;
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
        float damageToAdd = instance.getDamage();
        float healthToConsume = instance.getCost();

        //health cost goes straight through, it can't be reduced
        Player player = damage.getPlayer();
        if (player != null)
            player.hurt(player.damageSources().source(ECDamageTypes.ECHO_NO_KNOCKBACK), healthToConsume);

        return damageToAdd;
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance instance)
    {
        return Component.literal("A price to pay");
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.COST, Perk.DAMAGE);
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        return List.of(line("Spend %s health for ", num(instance, Perk.COST)).append(damageLine(stack, instance, num(instance, Perk.DAMAGE), " damage")));
    }
}
