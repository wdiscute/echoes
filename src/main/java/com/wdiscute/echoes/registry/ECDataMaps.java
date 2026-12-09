package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.perk.PerkInstance;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

import java.util.List;

public interface ECDataMaps
{
    //perks a player has while the effect is active, one list per effect level
    //data/echoes/data_maps/mob_effect/effect_perks.json
    DataMapType<MobEffect, List<List<PerkInstance>>> EFFECT_PERKS = DataMapType.builder(
                    Echoes.rl("effect_perks"), Registries.MOB_EFFECT, PerkInstance.CODEC.listOf().listOf())
            .synced(PerkInstance.CODEC.listOf().listOf(), false)
            .build();

    static void register(IEventBus eventBus)
    {
        eventBus.addListener(RegisterDataMapTypesEvent.class, event -> event.register(EFFECT_PERKS));
    }
}
