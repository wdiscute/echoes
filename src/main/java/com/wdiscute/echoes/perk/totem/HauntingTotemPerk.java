package com.wdiscute.echoes.perk.totem;

import com.wdiscute.echoes.entity.misc.totem.TotemEntity;
import com.wdiscute.echoes.perk.Keyword;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECKeywords;
import com.wdiscute.echoes.registry.ECParticles;
import com.wdiscute.echoes.registry.ECMobEffects;
import net.minecraft.core.particles.ParticleOptions;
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
        return ECParticles.SCULK_SOUL.get();
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.VALUE, Perk.DURATION, Perk.RANGE);
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance instance)
    {
        return Component.translatable("echoes.perk.haunting_totem.title");
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        return List.of(
                line("echoes.perk.haunting_totem.description.1", num(instance, Perk.VALUE)),
                line("echoes.perk.haunting_totem.description.2", num(instance, Perk.RANGE)),
                line("echoes.perk.haunting_totem.description.3", seconds(instance, Perk.DURATION))
        );
    }

    @Override
    public List<Keyword> getKeywords(ItemStack stack, PerkInstance instance)
    {
        return List.of(ECKeywords.TOTEM, ECKeywords.HAUNTING, ECKeywords.FAMINE);
    }
}
