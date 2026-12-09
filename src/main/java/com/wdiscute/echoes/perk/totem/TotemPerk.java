package com.wdiscute.echoes.perk.totem;

import com.wdiscute.echoes.entity.misc.totem.TotemEntity;
import com.wdiscute.echoes.perk.PerkInstance;
import net.minecraft.core.particles.ParticleOptions;

public interface TotemPerk
{
    void onTick(TotemEntity entity, PerkInstance amplifiers);

    //radius the totem works in, the entity draws it as a particle ring
    default float getRange(PerkInstance instance)
    {
        return instance.getRange();
    }

    //ticks the totem lasts before breaking, 0 or less lasts forever
    default int getDuration(PerkInstance instance)
    {
        return (int) instance.getDuration();
    }

    //particle used for the area ring
    ParticleOptions getAreaParticle();

    //particle shown on whatever the totem affected, see TotemEntity.showTrigger, null shows nothing
    default ParticleOptions getTriggerParticle()
    {
        return null;
    }
}
