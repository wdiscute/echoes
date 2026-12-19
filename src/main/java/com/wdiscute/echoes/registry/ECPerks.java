package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.perk.generic.*;
import com.wdiscute.echoes.perk.totem.HauntingTotemPerk;
import com.wdiscute.echoes.perk.totem.RecoveryTotemPerk;
import com.wdiscute.echoes.perk.unique.EchoBladePerk;
import com.wdiscute.echoes.perk.unique.QueensFinalePerk;
import com.wdiscute.echoes.perk.unique.QueensRequiemPerk;
import com.wdiscute.echoes.perk.unique.RamattraPerk;
import com.wdiscute.echoes.perk.unique.RotdrawPerk;
import com.wdiscute.echoes.perk.unique.ReaperPerk;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public interface ECPerks
{
    DeferredRegister<Perk> PERKS =
            DeferredRegister.create(Echoes.PERK, Echoes.MOD_ID);


    DeferredHolder<Perk, Perk> EMPTY_PERK = register("empty", EmptyPerk::new);

    //default
    DeferredHolder<Perk, Perk> SOUL_HEART = register("soul_heart", SoulHeartPerk::new);

    DeferredHolder<Perk, Perk> EXTRA_PHYSICAL_DAMAGE = register("extra_psysical_damage", () -> new ExtraDamagePerk(ECDamageTypes.PHYSICAL));
    DeferredHolder<Perk, Perk> EXTRA_SCULK_DAMAGE = register("extra_sculk_damage", () -> new ExtraDamagePerk(ECDamageTypes.SCULK));
    DeferredHolder<Perk, Perk> EXTRA_PRISMA_DAMAGE = register("extra_prisma_damage", () -> new ExtraDamagePerk(ECDamageTypes.PRISMA));
    DeferredHolder<Perk, Perk> EXTRA_SOUL_DAMAGE = register("extra_soul_damage", () -> new ExtraDamagePerk(ECDamageTypes.SOUL));
    DeferredHolder<Perk, Perk> EXTRA_SCULK_DAMAGE_ON_FESTER = register("extra_sculk_damage_on_fester", () -> new ExtraDamageOnFesterPerk(ECDamageTypes.SCULK));
    DeferredHolder<Perk, Perk> PERCENT_PRISMA_DAMAGE = register("percent_prisma_damage", () -> new PercentDamageBoostPerk(ECDamageTypes.PRISMA));
    DeferredHolder<Perk, Perk> PERCENT_SOUL_DAMAGE = register("percent_soul_damage", () -> new PercentDamageBoostPerk(ECDamageTypes.SOUL));
    DeferredHolder<Perk, Perk> PERCENT_SCULK_DAMAGE = register("percent_sculk_damage", () -> new PercentDamageBoostPerk(ECDamageTypes.SCULK));
    DeferredHolder<Perk, Perk> PERCENT_LACERATE_DAMAGE = register("percent_lacerate_damage", () -> new PercentDamageBoostPerk(ECDamageTypes.LACERATE));
    //DeferredHolder<Perk, Perk> EXTRA_SCULK_DAMAGE = register("extra_sculk_damage", ExtraSculkDamagePerk::new);
    //DeferredHolder<Perk, Perk> EXTRA_TICKS_PER_KILL = register("extra_ticks_per_kill", ExtraTicksPerKillPerk::new);
    DeferredHolder<Perk, Perk> EXTRA_FLAT_SOULS = register("extra_flat_souls", ExtraFlatSoulsPerk::new);
    DeferredHolder<Perk, Perk> EXTRA_PERCENTAGE_SOULS = register("extra_percentage_souls", ExtraPercentageSoulsPerk::new);
    DeferredHolder<Perk, Perk> EXTRA_DAMAGE_CONSUMES_SOULS = register("extra_damage_consumes_souls", ExtraDamageConsumesSoulsPerk::new);
    DeferredHolder<Perk, Perk> EXTRA_DAMAGE_CONSUMES_HEALTH = register("extra_damage_consumes_health", ExtraDamageConsumesHealthPerk::new);
    //DeferredHolder<Perk, Perk> EXTRA_DAMAGE_CONSUMES_TIME = register("extra_damage_consumes_time", ExtraDamageConsumesTimePerk::new);

    //reduces every damage type
    DeferredHolder<Perk, Perk> FLAT_REDUCE_DAMAGE_TAKEN = register("flat_reduce_damage_taken", () -> new FlatReduceDamageTakenPerk(null));
    DeferredHolder<Perk, Perk> FLAT_INCREASE_DAMAGE_TAKEN = register("flat_increase_damage_taken", FlatIncreaseDamageTakenPerk::new);
    DeferredHolder<Perk, Perk> PERCENT_SCULK_DAMAGE_TAKEN = register("percent_sculk_damage_taken", () -> new PercentDamageTakenPerk(ECDamageTypes.SCULK));
    DeferredHolder<Perk, Perk> PERCENT_PRISMA_DAMAGE_TAKEN = register("percent_prisma_damage_taken", () -> new PercentDamageTakenPerk(ECDamageTypes.PRISMA));
    DeferredHolder<Perk, Perk> PERCENT_SOUL_DAMAGE_TAKEN = register("percent_soul_damage_taken", () -> new PercentDamageTakenPerk(ECDamageTypes.SOUL));
    //DeferredHolder<Perk, Perk> INCREASE_TIME_ON_ENTERING_LEVEL = register("increase_time_on_entering_level", IncreaseTimeOnEnteringLevelPerk::new);

    //totem
    DeferredHolder<Perk, Perk> RECOVERY_TOTEM = register("recovery_totem", RecoveryTotemPerk::new);
    DeferredHolder<Perk, Perk> HAUNTING_TOTEM = register("haunting_totem", HauntingTotemPerk::new);


    //fake perks
    DeferredHolder<Perk, Perk> RAMATTRA = register("ramattra", RamattraPerk::new);
    DeferredHolder<Perk, Perk> ECHO_BLADE = register("echo_blade", EchoBladePerk::new);
    DeferredHolder<Perk, Perk> QUEENS_REQUIEM = register("queens_requiem", QueensRequiemPerk::new);
    DeferredHolder<Perk, Perk> QUEENS_FINALE = register("queens_finale", QueensFinalePerk::new);
    DeferredHolder<Perk, Perk> ROTDRAW = register("rotdraw", RotdrawPerk::new);
    DeferredHolder<Perk, Perk> REAPER = register("reaper", ReaperPerk::new);


    static DeferredHolder<Perk, Perk> register(String name, Supplier<Perk> perk)
    {
        return PERKS.register(name, perk);
    }

    static void register(IEventBus eventBus)
    {
        PERKS.register(eventBus);
    }
}
