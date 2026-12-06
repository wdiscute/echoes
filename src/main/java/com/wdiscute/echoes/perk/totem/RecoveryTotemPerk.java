package com.wdiscute.echoes.perk.totem;

import com.wdiscute.echoes.entity.misc.totem.TotemEntity;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.perk.SimplePerk;
import com.wdiscute.echoes.timeless.TimelessData;
import net.minecraft.ChatFormatting;
import com.wdiscute.echoes.registry.ECParticles;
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
        if (entity.player == null)
            return;

        if(entity.cooldown > 0)
        {
            entity.cooldown--;
        }
        else
        {
            //only players missing health can be healed
            List<Player> players = new ArrayList<>();
            for (Player player : entity.getPlayersInRange(getRange(instance)))
            {
                if (player.getHealth() < player.getMaxHealth())
                    players.add(player);
            }

            //nobody to heal, keep checking every tick
            if (players.isEmpty())
                return;

            //owner pays cost per heal, skip healing if they can't
            if (!TimelessData.consumeSouls(entity.player, instance.getCost()))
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
        return ECParticles.SCULK_STAR.get();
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
        list.add(line("Summon for %s souls, then %s souls per heal", num(instance, Perk.VALUE), num(instance, Perk.COST)));
        list.add(line("Heals %s every %s ticks within %s blocks", num(instance, Perk.HEAL), num(instance, Perk.COOLDOWN), num(instance, Perk.RANGE)));
        list.add(line("Lasts %s ticks", num(instance, Perk.DURATION)));

        return list;
    }
}
