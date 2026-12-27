package com.wdiscute.echoes.timeless;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.registry.ECDataEntries;
import com.wdiscute.echoes.restrictions.Restriction;
import com.wdiscute.echoes.timeless.type.DefaultTimelessType;
import com.wdiscute.echoes.timeless.type.HubTimelessType;
import com.wdiscute.echoes.timeless.type.TimelessType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.apache.commons.lang3.StringUtils;

import javax.annotation.Nullable;
import java.util.List;

public record TimelessLevelEntry(ResourceLocation id, int weight, List<Restriction> restrictions, TimelessType type)
{
    public static final TimelessLevelEntry HUB = new TimelessLevelEntry(Echoes.rl("timeless/hub"), 0, List.of(), new HubTimelessType());

    public static final Codec<TimelessLevelEntry> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    ResourceLocation.CODEC.fieldOf("id").forGetter(TimelessLevelEntry::id),
                    Codec.INT.fieldOf("weight").forGetter(TimelessLevelEntry::weight),
                    Restriction.CODEC.listOf().optionalFieldOf("restrictions", List.of()).forGetter(TimelessLevelEntry::restrictions),
                    TimelessType.CODEC.optionalFieldOf("type", new DefaultTimelessType()).forGetter(TimelessLevelEntry::type)
            ).apply(instance, TimelessLevelEntry::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, TimelessLevelEntry> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public int getWeight(@Nullable TimelessInstance instance, @Nullable Player player)
    {
        return Restriction.resolveWeight(weight, restrictions, instance, player, null);
    }

    //translated name, or one made from the id
    public Component getName()
    {
        String[] words = id.getPath().substring(id.getPath().lastIndexOf('/') + 1).split("_");
        for (int i = 0; i < words.length; i++)
            words[i] = StringUtils.capitalize(words[i]);

        return Component.translatableWithFallback("echoes." + id.toLanguageKey(), String.join(" ", words));
    }

    public static @Nullable TimelessLevelEntry get(ResourceLocation id)
    {
        return ECDataEntries.TIMELESS_LEVELS.get()
                .stream()
                .filter(o -> o.id.equals(id))
                .findFirst()
                .orElse(null);
    }

    public static @Nullable TimelessLevelEntry getRandomLevel(ServerLevel sl, @Nullable TimelessInstance instance, @Nullable Player player, boolean anomaly)
    {
        List<TimelessLevelEntry> entries = ECDataEntries.TIMELESS_LEVELS.get()
                .stream()
                .filter(o -> o.type.isAnomaly() == anomaly)
                .toList();

        if (entries.isEmpty())
            return null;

        int[] weights = new int[entries.size()];
        int totalWeight = 0;

        for (int i = 0; i < entries.size(); i++)
        {
            weights[i] = entries.get(i).getWeight(instance, player);
            totalWeight += weights[i];
        }

        if (totalWeight <= 0)
            return null;

        int random = sl.getRandom().nextInt(totalWeight);

        for (int i = 0; i < entries.size(); i++)
        {
            random -= weights[i];

            if (random < 0)
                return entries.get(i);
        }

        return null;
    }
}
