package com.wdiscute.echoes.perk.generic;

import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.perk.SimplePerk;
import com.wdiscute.echoes.timeless.TimelessData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class ExtraDamageConsumesHealthPerk extends SimplePerk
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
    public List<MutableComponent> getTooltip(ItemStack stack, PerkInstance instance)
    {
        return List.of(Component.literal("A price to pay").withStyle(ChatFormatting.DARK_PURPLE).withStyle(ChatFormatting.BOLD));
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.COST, Perk.DAMAGE);
    }

    @Override
    public List<MutableComponent> getShopExtendedTooltip(ItemStack stack, PerkInstance instance)
    {
        List<MutableComponent> list = new ArrayList<>();

        list.add(Component.literal("A price to pay").withStyle(ChatFormatting.DARK_PURPLE).withStyle(ChatFormatting.BOLD));
        list.add(line("Spend %s health for ", num(instance, Perk.COST)).append(damageLine(stack, instance, num(instance, Perk.DAMAGE), " damage")));

        return list;
    }
}
