package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.timeless.type.BossShortcutTimelessType;
import com.wdiscute.echoes.timeless.type.DefaultTimelessType;
import com.wdiscute.echoes.timeless.type.HubTimelessType;
import com.wdiscute.echoes.timeless.type.KillEnemiesTimelessType;
import com.wdiscute.echoes.timeless.type.TimelessType;
import com.wdiscute.echoes.timeless.type.TutorialTimelessType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface ECTimelessTypes
{
    DeferredRegister<TimelessType> TIMELESS_TYPES =
            DeferredRegister.create(Echoes.TIMELESS_TYPE_REGISTRY, Echoes.MOD_ID);

    DeferredHolder<TimelessType, TimelessType> DEFAULT =
            TIMELESS_TYPES.register("default", DefaultTimelessType::new);

    DeferredHolder<TimelessType, TimelessType> HUB =
            TIMELESS_TYPES.register("hub", HubTimelessType::new);

    DeferredHolder<TimelessType, TimelessType> TUTORIAL =
            TIMELESS_TYPES.register("tutorial", TutorialTimelessType::new);

    DeferredHolder<TimelessType, TimelessType> KILL_ENEMIES =
            TIMELESS_TYPES.register("kill_enemies", KillEnemiesTimelessType::new);

    DeferredHolder<TimelessType, TimelessType> BOSS_SHORTCUT =
            TIMELESS_TYPES.register("boss_shortcut", () -> new BossShortcutTimelessType());

    static void register(IEventBus eventBus)
    {
        TIMELESS_TYPES.register(eventBus);
    }
}
