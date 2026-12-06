package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.perk.PerkTag;
import net.minecraft.resources.ResourceKey;

public interface ECPerkTags
{
    //damage types
    PerkTag PHYSICAL_DAMAGE = damage(ECDamageTypes.PHYSICAL);
    PerkTag SCULK_DAMAGE = damage(ECDamageTypes.SCULK);
    PerkTag PRISMA_DAMAGE = damage(ECDamageTypes.PRISMA);
    PerkTag LACERATE_DAMAGE = damage(ECDamageTypes.LACERATE);
    PerkTag SOUL_DAMAGE = damage(ECDamageTypes.SOUL);

    //mechanics
    PerkTag LACERATE = new PerkTag("lacerate");
    PerkTag TOTEM = new PerkTag("totem");

    //tag for a damage type, e.g. echoes:soul -> soul_damage
    static PerkTag damage(ResourceKey<EchoDamageType> type)
    {
        return new PerkTag(type.location().getPath() + "_damage");
    }
}
