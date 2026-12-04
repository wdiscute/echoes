package com.wdiscute.echoes.timeless;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.registry.ECDataEntries;
import com.wdiscute.echoes.restrictions.Restriction;
import com.wdiscute.utils.Counter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;

public record TimelessLevelEntry(ResourceLocation id, int weight, int maxUses, List<Restriction> restrictions)
{
    public static final TimelessLevelEntry HUB = new TimelessLevelEntry(Echoes.rl("timeless/hub"), 0, Integer.MAX_VALUE, List.of());
    public static final TimelessLevelEntry TUTORIAL = new TimelessLevelEntry(Echoes.rl("timeless/starter"), 0, Integer.MAX_VALUE, List.of());

    public static final Codec<TimelessLevelEntry> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    ResourceLocation.CODEC.fieldOf("id").forGetter(TimelessLevelEntry::id),
                    Codec.INT.fieldOf("weight").forGetter(TimelessLevelEntry::weight),
                    Codec.INT.optionalFieldOf("max_uses_per_player", Integer.MAX_VALUE).forGetter(TimelessLevelEntry::maxUses),
                    Restriction.CODEC.listOf().optionalFieldOf("restrictions", List.of()).forGetter(TimelessLevelEntry::restrictions)
            ).apply(instance, TimelessLevelEntry::new)
    );

    public int getWeight(@Nullable TimelessInstance instance, @Nullable Player player)
    {
        return Restriction.resolveWeight(weight, restrictions, instance, player, null);
    }

    public static @Nullable TimelessLevelEntry getRandomLevel(ServerLevel sl, Counter<ResourceLocation> levelsCompleted, @Nullable TimelessInstance instance, @Nullable Player player)
    {
        List<TimelessLevelEntry> entries = ECDataEntries.TIMELESS_LEVELS.get()
                .stream()
                .filter(o -> o.maxUses > levelsCompleted.get(o.id))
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
