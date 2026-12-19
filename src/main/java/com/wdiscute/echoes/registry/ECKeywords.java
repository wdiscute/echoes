package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.perk.Keyword;
import net.minecraft.resources.ResourceKey;

import java.util.List;

public interface ECKeywords
{
    //damage types
    Keyword PHYSICAL_DAMAGE = damage(ECDamageTypes.PHYSICAL);
    Keyword SCULK_DAMAGE = damage(ECDamageTypes.SCULK);
    Keyword PRISMA_DAMAGE = damage(ECDamageTypes.PRISMA);
    Keyword LACERATE_DAMAGE = damage(ECDamageTypes.LACERATE);
    Keyword SOUL_DAMAGE = damage(ECDamageTypes.SOUL);

    //mechanics
    Keyword LACERATE = new Keyword("lacerate");
    Keyword TOTEM = new Keyword("totem");
    Keyword SOULS = new Keyword("souls");
    Keyword FESTER = new Keyword("fester");

    //effects, same id as the effect
    Keyword RESONANCE = new Keyword("resonance");
    Keyword REFRACTION = new Keyword("refraction");
    Keyword HAUNTING = new Keyword("haunting");
    Keyword DISSONANCE = new Keyword("dissonance");
    Keyword FRACTURE = new Keyword("fracture");
    Keyword SEVERANCE = new Keyword("severance");
    Keyword HARVEST = new Keyword("harvest");
    Keyword FAMINE = new Keyword("famine");

    //keyword for a damage type, e.g. echoes:soul -> soul_damage
    static Keyword damage(ResourceKey<EchoDamageType> type)
    {
        return new Keyword(type.location().getPath() + "_damage");
    }

    //damage type keyword, lacerate damage also gets the lacerate keyword
    static List<Keyword> forDamage(ResourceKey<EchoDamageType> type)
    {
        if (type == ECDamageTypes.LACERATE)
            return List.of(damage(type), LACERATE);

        return List.of(damage(type));
    }
}
