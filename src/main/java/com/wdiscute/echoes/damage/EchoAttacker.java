package com.wdiscute.echoes.damage;

import net.minecraft.resources.ResourceKey;

public interface EchoAttacker
{
    ResourceKey<EchoDamageType> getMeleeDamageType();
}
