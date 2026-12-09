package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.effect.PerkMobEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface ECMobEffects
{
    DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, Echoes.MOD_ID);

    //extra damage, perks come from data map
    DeferredHolder<MobEffect, MobEffect> RESONANCE = MOB_EFFECTS.register("resonance", () -> new PerkMobEffect(MobEffectCategory.BENEFICIAL, 0x29DFEB));
    DeferredHolder<MobEffect, MobEffect> REFRACTION = MOB_EFFECTS.register("refraction", () -> new PerkMobEffect(MobEffectCategory.BENEFICIAL, 0xFF9EE6));
    DeferredHolder<MobEffect, MobEffect> HAUNTING = MOB_EFFECTS.register("haunting", () -> new PerkMobEffect(MobEffectCategory.BENEFICIAL, 0x3FC5D6));

    //extra damage taken
    DeferredHolder<MobEffect, MobEffect> DISSONANCE = MOB_EFFECTS.register("dissonance", () -> new PerkMobEffect(MobEffectCategory.HARMFUL, 0x0A6E78));
    DeferredHolder<MobEffect, MobEffect> FRACTURE = MOB_EFFECTS.register("fracture", () -> new PerkMobEffect(MobEffectCategory.HARMFUL, 0xB5A2FF));
    DeferredHolder<MobEffect, MobEffect> SEVERANCE = MOB_EFFECTS.register("severance", () -> new PerkMobEffect(MobEffectCategory.HARMFUL, 0xA6F4FF));

    //souls gained
    DeferredHolder<MobEffect, MobEffect> HARVEST = MOB_EFFECTS.register("harvest", () -> new PerkMobEffect(MobEffectCategory.BENEFICIAL, 0x7FE8F5));
    DeferredHolder<MobEffect, MobEffect> FAMINE = MOB_EFFECTS.register("famine", () -> new PerkMobEffect(MobEffectCategory.HARMFUL, 0x2B5F66));

    static void register(IEventBus eventBus)
    {
        MOB_EFFECTS.register(eventBus);
    }
}
