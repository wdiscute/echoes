package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import com.mojang.serialization.Codec;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.utils.Utils;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

import java.util.List;

public interface ECDataMaps
{
    //perks a player has while the effect is active, one list per effect level
    DataMapType<MobEffect, List<List<PerkInstance>>> EFFECT_PERKS = DataMapType.builder(
                    Echoes.rl("effect_perks"), Registries.MOB_EFFECT, PerkInstance.CODEC.listOf().listOf())
            .synced(PerkInstance.CODEC.listOf().listOf(), false)
            .build();

    //time a closed portal loses when fed the item, percent of the time left and flat seconds
    DataMapType<Item, Utils.Duo<Float, Integer>> PORTAL_FEEDING = DataMapType.builder(
                    Echoes.rl("portal_feeding"), Registries.ITEM, Utils.Duo.codec(Codec.FLOAT, "percent", Codec.INT, "seconds"))
            .synced(Utils.Duo.codec(Codec.FLOAT, "percent", Codec.INT, "seconds"), false)
            .build();

    static void register(IEventBus eventBus)
    {
        eventBus.addListener(RegisterDataMapTypesEvent.class, event ->
        {
            event.register(EFFECT_PERKS);
            event.register(PORTAL_FEEDING);
        });
    }
}
