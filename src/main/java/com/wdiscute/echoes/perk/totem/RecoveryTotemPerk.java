package com.wdiscute.echoes.perk.totem;

import com.wdiscute.echoes.entity.misc.totem.TotemEntity;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.perk.SimplePerk;
import com.wdiscute.echoes.timeless.TimelessData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class RecoveryTotemPerk extends SimplePerk implements TotemPerk
{
    @Override
    public void onTick(TotemEntity entity, PerkInstance instance)
    {
        //owner pays cost every tick, the totem breaks once they can't (or are gone after a reload)
        if (entity.player == null || !TimelessData.consumeSouls(entity.player, instance.getCost()))
        {
            entity.discard();
            return;
        }

        if(entity.cooldown > 0)
        {
            entity.cooldown--;
        }
        else
        {
            List<Player> players = entity.getPlayersInRange(getRange(instance));

            //nobody in range, keep checking every tick
            if (players.isEmpty())
                return;

            for (Player player : players)
            {
                player.heal(instance.getHeal());
                entity.showTrigger(getTriggerParticle(), player);
            }

            entity.cooldown = (int) instance.getCooldown();
        }
    }

    @Override
    public ParticleOptions getAreaParticle()
    {
        return ParticleTypes.HAPPY_VILLAGER;
    }

    @Override
    public ParticleOptions getTriggerParticle()
    {
        return ParticleTypes.HEART;
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.VALUE, Perk.COST, Perk.DURATION, Perk.HEAL, Perk.COOLDOWN, Perk.RANGE);
    }

    @Override
    public List<MutableComponent> getTooltip(ItemStack stack, PerkInstance instance)
    {
        return List.of(Component.literal("Recovery Aura").withStyle(ChatFormatting.DARK_PURPLE).withStyle(ChatFormatting.BOLD));
    }

    @Override
    public List<MutableComponent> getShopExtendedTooltip(ItemStack stack, PerkInstance instance)
    {
        List<MutableComponent> list = new ArrayList<>();

        list.add(Component.literal("Recovery Aura").withStyle(ChatFormatting.DARK_PURPLE).withStyle(ChatFormatting.BOLD));
        list.add(Component.literal("Costs " + format(instance, Perk.VALUE) + " souls to summon"));
        list.add(Component.literal("and " + format(instance, Perk.COST) + " souls every tick it stays up"));
        list.add(Component.literal("Lasts " + format(instance, Perk.DURATION) + " ticks"));
        list.add(Component.literal("Recovers " + format(instance, Perk.HEAL) + " health every " + format(instance, Perk.COOLDOWN) + " ticks"));
        list.add(Component.literal("to players within " + format(instance, Perk.RANGE) + " blocks"));

        return list;
    }
}
