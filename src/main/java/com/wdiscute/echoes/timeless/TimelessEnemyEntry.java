package com.wdiscute.echoes.timeless;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.restrictions.Restriction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;
import java.util.List;

public record TimelessEnemyEntry(ResourceLocation id, int weight, float healthIncrease, float damageIncrease,
                                 float lootRolls, List<Restriction> restrictions)
{
    public static final Codec<TimelessEnemyEntry> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    ResourceLocation.CODEC.fieldOf("id").forGetter(TimelessEnemyEntry::id),
                    Codec.INT.fieldOf("weight").forGetter(TimelessEnemyEntry::weight),
                    Codec.FLOAT.fieldOf("health_increase_per_depth").forGetter(TimelessEnemyEntry::healthIncrease),
                    Codec.FLOAT.fieldOf("damage_increase_per_depth").forGetter(TimelessEnemyEntry::damageIncrease),
                    Codec.FLOAT.fieldOf("loot_rolls").forGetter(TimelessEnemyEntry::lootRolls),
                    Restriction.CODEC.listOf().optionalFieldOf("restrictions", List.of()).forGetter(TimelessEnemyEntry::restrictions)
            ).apply(instance, TimelessEnemyEntry::new)
    );

    public int getWeight(@Nullable TimelessInstance instance, @Nullable Entity entity)
    {
        return Restriction.resolveWeight(weight, restrictions, instance, entity);
    }

    public static @Nullable TimelessEnemyEntry getRandomEnemy(ServerLevel sl, List<TimelessEnemyEntry> allEnemies, @Nullable TimelessInstance instance, @Nullable Entity entity)
    {
        if (allEnemies.isEmpty())
            return null;

        int[] weights = new int[allEnemies.size()];
        int totalWeight = 0;

        for (int i = 0; i < allEnemies.size(); i++)
        {
            weights[i] = allEnemies.get(i).getWeight(instance, entity);
            totalWeight += weights[i];
        }

        if (totalWeight <= 0)
            return null;

        int random = sl.getRandom().nextInt(totalWeight);

        for (int i = 0; i < allEnemies.size(); i++)
        {
            random -= weights[i];

            if (random < 0)
                return allEnemies.get(i);
        }

        return null;
    }
}
