package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.restrictions.Restriction;
import com.wdiscute.echoes.restrictions.AdvancementRestriction;
import com.wdiscute.echoes.restrictions.ChanceRestriction;
import com.wdiscute.echoes.restrictions.MaxUsesRestriction;
import com.wdiscute.echoes.restrictions.DepthBiasRestriction;
import com.wdiscute.echoes.restrictions.DepthRestriction;
import com.wdiscute.echoes.restrictions.EmptyRestriction;
import com.wdiscute.echoes.restrictions.HasItemRestriction;
import com.wdiscute.echoes.restrictions.KilledEntityRestriction;
import com.wdiscute.echoes.restrictions.TimelessItemsRestriction;
import com.wdiscute.echoes.restrictions.TotalItemsRestriction;
import com.wdiscute.echoes.restrictions.WispsRestriction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public interface ECRestrictions
{
    DeferredRegister<Restriction> RESTRICTIONS =
            DeferredRegister.create(Echoes.RESTRICTION_REGISTRY, Echoes.MOD_ID);

    DeferredHolder<Restriction, Restriction> EMPTY =
            registerRestriction("empty", EmptyRestriction::new);

    DeferredHolder<Restriction, Restriction> DEPTH =
            registerRestriction("depth", DepthRestriction::new);

    DeferredHolder<Restriction, Restriction> DEPTH_BIAS =
            registerRestriction("depth_bias", DepthBiasRestriction::new);

    DeferredHolder<Restriction, Restriction> ADVANCEMENT =
            registerRestriction("advancement", AdvancementRestriction::new);

    DeferredHolder<Restriction, Restriction> HAS_ITEM =
            registerRestriction("has_item", HasItemRestriction::new);

    DeferredHolder<Restriction, Restriction> TOTAL_ITEMS =
            registerRestriction("total_items", TotalItemsRestriction::new);

    DeferredHolder<Restriction, Restriction> TIMELESS_ITEMS =
            registerRestriction("timeless_items", TimelessItemsRestriction::new);

    DeferredHolder<Restriction, Restriction> KILLED_ENTITY =
            registerRestriction("killed_entity", KilledEntityRestriction::new);

    DeferredHolder<Restriction, Restriction> MAX_USES =
            registerRestriction("max_uses", MaxUsesRestriction::new);

    DeferredHolder<Restriction, Restriction> CHANCE =
            registerRestriction("chance", ChanceRestriction::new);

    DeferredHolder<Restriction, Restriction> WISPS =
            registerRestriction("wisps", WispsRestriction::new);






    static DeferredHolder<Restriction, Restriction> registerRestriction(String name, Supplier<Restriction> sup)
    {
        return RESTRICTIONS.register(name, sup);
    }

    static void register(IEventBus eventBus)
    {
        RESTRICTIONS.register(eventBus);
    }
}
