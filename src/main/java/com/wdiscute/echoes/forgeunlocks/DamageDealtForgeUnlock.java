package com.wdiscute.echoes.forgeunlocks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECForgeUnlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.DeferredHolder;

public class DamageDealtForgeUnlock extends ForgeUnlock
{
    public static final MapCodec<DamageDealtForgeUnlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    ResourceKey.codec(Echoes.DAMAGE_TYPE_KEY).fieldOf("damage_type").forGetter(o -> o.damageType),
                    Codec.FLOAT.fieldOf("amount").forGetter(o -> o.amount)
            ).apply(instance, DamageDealtForgeUnlock::new));

    private final ResourceKey<EchoDamageType> damageType;
    private final float amount;

    public DamageDealtForgeUnlock()
    {
        this(ECDamageTypes.PHYSICAL, 100);
    }

    public DamageDealtForgeUnlock(ResourceKey<EchoDamageType> damageType, float amount)
    {
        this.damageType = damageType;
        this.amount = amount;
    }

    //total damage of the type the player ever dealt
    @Override
    public boolean isMet(ServerPlayer sp)
    {
        return sp.getData(ECDataAttachments.DAMAGE_DEALT).getOrDefault(damageType, 0f) >= amount;
    }

    @Override
    public Component getDefaultDescription()
    {
        return Component.translatable("echoes.forge_unlock.damage_dealt", Echoes.FORMAT.format(amount), EchoDamageType.name(damageType));
    }

    @Override
    public MapCodec<? extends ForgeUnlock> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<ForgeUnlock, ForgeUnlock> getRegistryHolder()
    {
        return ECForgeUnlocks.DAMAGE_DEALT;
    }
}
