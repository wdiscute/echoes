package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamageType;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageScaling;
import net.minecraft.world.damagesource.DamageType;

public interface ECDamageTypes
{
    //themed types
    ResourceKey<EchoDamageType> PHYSICAL = key("physical");
    ResourceKey<EchoDamageType> SCULK = key("sculk");
    ResourceKey<EchoDamageType> PRISMA = key("prisma");
    ResourceKey<EchoDamageType> LACERATE = key("lacerate");
    ResourceKey<EchoDamageType> SOUL = key("soul");

    //vanilla types every echo damage is applied through, they skip armor, enchantments, effects and shields
    ResourceKey<DamageType> ECHO = ResourceKey.create(Registries.DAMAGE_TYPE, Echoes.rl("echo"));
    ResourceKey<DamageType> ECHO_NO_KNOCKBACK = ResourceKey.create(Registries.DAMAGE_TYPE, Echoes.rl("echo_no_knockback"));

    static ResourceKey<EchoDamageType> key(String name)
    {
        return ResourceKey.create(Echoes.DAMAGE_TYPE_KEY, Echoes.rl(name));
    }

    static void bootstrap(BootstrapContext<EchoDamageType> context)
    {
        context.register(PHYSICAL, new EchoDamageType(true));
        context.register(SCULK, new EchoDamageType(true));
        context.register(PRISMA, new EchoDamageType(true));
        context.register(LACERATE, new EchoDamageType(true));
        context.register(SOUL, new EchoDamageType(true));
    }

    static void bootstrapVanilla(BootstrapContext<DamageType> context)
    {
        context.register(ECHO, new DamageType("echoes.echo", DamageScaling.NEVER, 0.0F));
        context.register(ECHO_NO_KNOCKBACK, new DamageType("echoes.echo", DamageScaling.NEVER, 0.0F));
    }
}
