package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public interface ECSounds
{
    DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, Echoes.MOD_ID);

    //portal
    Supplier<SoundEvent> PORTAL_FEED = registerSoundEvent("portal_feed");

    //wisp lantern
    Supplier<SoundEvent> WISP_HUM = registerSoundEvent("wisp_hum");
    Supplier<SoundEvent> WISP_TICK = registerSoundEvent("wisp_tick");

    private static Supplier<SoundEvent> registerSoundEvent(String name)
    {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(Echoes.rl(name)));
    }

    static void register(IEventBus eventBus)
    {
        SOUND_EVENTS.register(eventBus);
    }
}
