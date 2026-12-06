package com.wdiscute.echoes.damage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.libtooltips.Tooltips;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record EchoDamageType(boolean reducible)
{
    public static final Codec<EchoDamageType> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.BOOL.fieldOf("reducible").forGetter(EchoDamageType::reducible)
            ).apply(instance, EchoDamageType::new)
    );

    public static String translationKey(ResourceKey<EchoDamageType> type)
    {
        return "echoes.damage_type." + type.location().getPath();
    }

    public static MutableComponent name(ResourceKey<EchoDamageType> type)
    {
        return Tooltips.resolveTagsToComponentFromTranslationKey(translationKey(type));
    }

    public static boolean isReducible(Level level, ResourceKey<EchoDamageType> type)
    {
        return level.registryAccess().registry(Echoes.DAMAGE_TYPE_KEY)
                .flatMap(o -> o.getOptional(type))
                .map(EchoDamageType::reducible)
                .orElse(true);
    }
}
