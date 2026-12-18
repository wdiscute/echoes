package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface ECTriggers
{
    DeferredRegister<CriterionTrigger<?>> TRIGGERS =
            DeferredRegister.create(Registries.TRIGGER_TYPE, Echoes.MOD_ID);

    DeferredHolder<CriterionTrigger<?>, PlayerTrigger> FOUND_PORTAL =
            TRIGGERS.register("found_portal", PlayerTrigger::new);

    DeferredHolder<CriterionTrigger<?>, PlayerTrigger> PICKED_UP_TIMELESS_LOOT =
            TRIGGERS.register("picked_up_timeless_loot", PlayerTrigger::new);

    DeferredHolder<CriterionTrigger<?>, PlayerTrigger> DIED_IN_TIMELESS =
            TRIGGERS.register("died_in_timeless", PlayerTrigger::new);

    DeferredHolder<CriterionTrigger<?>, PlayerTrigger> TIME_IN_TIMELESS =
            TRIGGERS.register("time_in_timeless", PlayerTrigger::new);

    DeferredHolder<CriterionTrigger<?>, PlayerTrigger> ITEM_FORGED =
            TRIGGERS.register("item_forged", PlayerTrigger::new);

    DeferredHolder<CriterionTrigger<?>, PlayerTrigger> ITEM_TEMPERED =
            TRIGGERS.register("item_tempered", PlayerTrigger::new);

    static void register(IEventBus eventBus)
    {
        TRIGGERS.register(eventBus);
    }
}
