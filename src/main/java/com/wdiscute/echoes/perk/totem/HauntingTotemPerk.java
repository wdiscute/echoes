package com.wdiscute.echoes.perk.totem;

import com.wdiscute.echoes.entity.misc.totem.TotemEntity;
import com.wdiscute.echoes.perk.Keyword;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECKeywords;
import com.wdiscute.echoes.registry.ECMobEffects;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class HauntingTotemPerk extends Perk implements TotemPerk
{
    @Override
    public void onTick(TotemEntity entity, PerkInstance instance)
    {
        //haunting III and famine III for 3 seconds, refreshed while in range
        for (Player player : entity.getPlayersInRange(getRange(instance)))
        {
            player.addEffect(new MobEffectInstance(ECMobEffects.HAUNTING, 60, 2));
            player.addEffect(new MobEffectInstance(ECMobEffects.FAMINE, 60, 2));
        }
    }

    @Override
    public ParticleOptions getAreaParticle()
    {
        return ParticleTypes.SCULK_SOUL;
    }

    @Override
    public ParticleOptions getTriggerParticle()
    {
        return ParticleTypes.SOUL;
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.VALUE, Perk.DURATION, Perk.RANGE);
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance instance)
    {
        return Component.literal("Haunting Aura");
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        return List.of(
                line("Summon for %s souls", num(instance, Perk.VALUE)),
                line("Grants Haunting and Famine within %s blocks", num(instance, Perk.RANGE)),
                line("Lasts %s ticks", num(instance, Perk.DURATION))
        );
    }

    @Override
    public List<Keyword> getKeywords(ItemStack stack, PerkInstance instance)
    {
        return List.of(ECKeywords.TOTEM, ECKeywords.HAUNTING, ECKeywords.FAMINE);
    }
}
