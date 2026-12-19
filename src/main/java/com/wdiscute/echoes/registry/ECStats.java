package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface ECStats
{
    DeferredRegister<ResourceLocation> STATS =
            DeferredRegister.create(Registries.CUSTOM_STAT, Echoes.MOD_ID);

    DeferredHolder<ResourceLocation, ResourceLocation> TIMELESS_DEATHS = register("timeless_deaths");
    DeferredHolder<ResourceLocation, ResourceLocation> TIMELESS_KILLS = register("timeless_kills");
    DeferredHolder<ResourceLocation, ResourceLocation> ITEMS_FORGED = register("items_forged");
    DeferredHolder<ResourceLocation, ResourceLocation> ITEMS_TEMPERED = register("items_tempered");
    DeferredHolder<ResourceLocation, ResourceLocation> LACERATE_STACKS_APPLIED = register("lacerate_stacks_applied");
    DeferredHolder<ResourceLocation, ResourceLocation> TIME_IN_TIMELESS = register("time_in_timeless");

    //stored times 10
    DeferredHolder<ResourceLocation, ResourceLocation> SOULS_CONSUMED = register("souls_consumed");
    DeferredHolder<ResourceLocation, ResourceLocation> SCULK_DAMAGE_DEALT = register("sculk_damage_dealt");
    DeferredHolder<ResourceLocation, ResourceLocation> PRISMA_DAMAGE_DEALT = register("prisma_damage_dealt");
    DeferredHolder<ResourceLocation, ResourceLocation> LACERATE_DAMAGE_DEALT = register("lacerate_damage_dealt");
    DeferredHolder<ResourceLocation, ResourceLocation> SOUL_DAMAGE_DEALT = register("soul_damage_dealt");
    DeferredHolder<ResourceLocation, ResourceLocation> FESTER_DAMAGE_DEALT = register("fester_damage_dealt");

    static DeferredHolder<ResourceLocation, ResourceLocation> register(String name)
    {
        return STATS.register(name, () -> Echoes.rl(name));
    }

    //creates the stats with their formatters
    static void setup(FMLCommonSetupEvent event)
    {
        event.enqueueWork(() ->
        {
            Stats.CUSTOM.get(TIMELESS_DEATHS.get(), StatFormatter.DEFAULT);
            Stats.CUSTOM.get(TIMELESS_KILLS.get(), StatFormatter.DEFAULT);
            Stats.CUSTOM.get(ITEMS_FORGED.get(), StatFormatter.DEFAULT);
            Stats.CUSTOM.get(ITEMS_TEMPERED.get(), StatFormatter.DEFAULT);
            Stats.CUSTOM.get(LACERATE_STACKS_APPLIED.get(), StatFormatter.DEFAULT);
            Stats.CUSTOM.get(TIME_IN_TIMELESS.get(), StatFormatter.TIME);
            Stats.CUSTOM.get(SOULS_CONSUMED.get(), StatFormatter.DIVIDE_BY_TEN);
            Stats.CUSTOM.get(SCULK_DAMAGE_DEALT.get(), StatFormatter.DIVIDE_BY_TEN);
            Stats.CUSTOM.get(PRISMA_DAMAGE_DEALT.get(), StatFormatter.DIVIDE_BY_TEN);
            Stats.CUSTOM.get(LACERATE_DAMAGE_DEALT.get(), StatFormatter.DIVIDE_BY_TEN);
            Stats.CUSTOM.get(SOUL_DAMAGE_DEALT.get(), StatFormatter.DIVIDE_BY_TEN);
            Stats.CUSTOM.get(FESTER_DAMAGE_DEALT.get(), StatFormatter.DIVIDE_BY_TEN);
        });
    }

    static void register(IEventBus eventBus)
    {
        STATS.register(eventBus);
        eventBus.addListener(ECStats::setup);
    }
}
