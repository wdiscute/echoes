package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.forgeunlocks.AdvancementForgeUnlock;
import com.wdiscute.echoes.forgeunlocks.BlueprintForgeUnlock;
import com.wdiscute.echoes.forgeunlocks.DamageDealtForgeUnlock;
import com.wdiscute.echoes.forgeunlocks.DepthReachedForgeUnlock;
import com.wdiscute.echoes.forgeunlocks.ForgeUnlock;
import com.wdiscute.echoes.forgeunlocks.FreeForgeUnlock;
import com.wdiscute.echoes.forgeunlocks.KilledEntityForgeUnlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public interface ECForgeUnlocks
{
    DeferredRegister<ForgeUnlock> FORGE_UNLOCKS =
            DeferredRegister.create(Echoes.FORGE_UNLOCK_REGISTRY, Echoes.MOD_ID);

    DeferredHolder<ForgeUnlock, ForgeUnlock> BLUEPRINT =
            registerForgeUnlock("blueprint", BlueprintForgeUnlock::new);

    DeferredHolder<ForgeUnlock, ForgeUnlock> FREE =
            registerForgeUnlock("free", FreeForgeUnlock::new);

    DeferredHolder<ForgeUnlock, ForgeUnlock> ADVANCEMENT =
            registerForgeUnlock("advancement", AdvancementForgeUnlock::new);

    DeferredHolder<ForgeUnlock, ForgeUnlock> KILLED_ENTITY =
            registerForgeUnlock("killed_entity", KilledEntityForgeUnlock::new);

    DeferredHolder<ForgeUnlock, ForgeUnlock> DEPTH_REACHED =
            registerForgeUnlock("depth_reached", DepthReachedForgeUnlock::new);

    DeferredHolder<ForgeUnlock, ForgeUnlock> DAMAGE_DEALT =
            registerForgeUnlock("damage_dealt", DamageDealtForgeUnlock::new);

    static DeferredHolder<ForgeUnlock, ForgeUnlock> registerForgeUnlock(String name, Supplier<ForgeUnlock> sup)
    {
        return FORGE_UNLOCKS.register(name, sup);
    }

    static void register(IEventBus eventBus)
    {
        FORGE_UNLOCKS.register(eventBus);
    }
}
