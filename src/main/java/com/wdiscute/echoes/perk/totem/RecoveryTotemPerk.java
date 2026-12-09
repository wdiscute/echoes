package com.wdiscute.echoes.perk.totem;

import com.wdiscute.echoes.entity.misc.totem.TotemEntity;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.timeless.TimelessData;
import com.wdiscute.echoes.registry.ECParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class RecoveryTotemPerk extends Perk implements TotemPerk
{
    @Override
    public void onTick(TotemEntity entity, PerkInstance instance)
    {
        if (entity.player == null)
            return;

        //counted down before checking so a cooldown of 20 heals every 20 ticks
        if (entity.cooldown > 0)
            entity.cooldown--;

        if (entity.cooldown > 0)
            return;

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
            entity.showTrigger(player);
        }

        entity.cooldown = (int) instance.getCooldown();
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
    public MutableComponent getTitle(ItemStack stack, PerkInstance instance)
    {
        return Component.translatable("echoes.perk.recovery_totem.title");
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        return List.of(
                line("echoes.perk.recovery_totem.description.1", num(instance, Perk.VALUE), num(instance, Perk.COST)),
                line("echoes.perk.recovery_totem.description.2", num(instance, Perk.HEAL), seconds(instance, Perk.COOLDOWN), num(instance, Perk.RANGE)),
                line("echoes.perk.recovery_totem.description.3", seconds(instance, Perk.DURATION))
        );
    }
}
