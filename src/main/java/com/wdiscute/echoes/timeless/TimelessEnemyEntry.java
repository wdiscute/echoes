package com.wdiscute.echoes.timeless;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.restrictions.Restriction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public record TimelessEnemyEntry(ResourceLocation id, CompoundTag nbt, int weight, float healthIncrease, float damageIncrease,
                                 float lootRolls, List<Restriction> restrictions)
{
    public static final Codec<TimelessEnemyEntry> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    ResourceLocation.CODEC.fieldOf("id").forGetter(TimelessEnemyEntry::id),
                    TagParser.LENIENT_CODEC.optionalFieldOf("nbt", new CompoundTag()).forGetter(TimelessEnemyEntry::nbt),
                    Codec.INT.fieldOf("weight").forGetter(TimelessEnemyEntry::weight),
                    Codec.FLOAT.fieldOf("health_increase_per_depth").forGetter(TimelessEnemyEntry::healthIncrease),
                    Codec.FLOAT.fieldOf("damage_increase_per_depth").forGetter(TimelessEnemyEntry::damageIncrease),
                    Codec.FLOAT.fieldOf("loot_rolls").forGetter(TimelessEnemyEntry::lootRolls),
                    Restriction.CODEC.listOf().optionalFieldOf("restrictions", List.of()).forGetter(TimelessEnemyEntry::restrictions)
            ).apply(instance, TimelessEnemyEntry::new)
    );

    public TimelessEnemyEntry(ResourceLocation id, int weight, float healthIncrease, float damageIncrease,
                              float lootRolls, List<Restriction> restrictions)
    {
        this(id, new CompoundTag(), weight, healthIncrease, damageIncrease, lootRolls, restrictions);
    }

    public void applyNbt(Entity entity)
    {
        if (nbt.isEmpty())
            return;

        UUID uuid = entity.getUUID();
        CompoundTag tag = entity.saveWithoutId(new CompoundTag());
        tag.merge(nbt);
        entity.load(tag);
        entity.setUUID(uuid);
    }

    public int getWeight(@Nullable TimelessInstance instance, @Nullable Player player)
    {
        return Restriction.resolveWeight(weight, restrictions, instance, player, null);
    }

    public static @Nullable TimelessEnemyEntry getRandomEnemy(ServerLevel sl, List<TimelessEnemyEntry> allEnemies, @Nullable TimelessInstance instance, @Nullable Player player)
    {
        if (allEnemies.isEmpty())
            return null;

        int[] weights = new int[allEnemies.size()];
        int totalWeight = 0;

        for (int i = 0; i < allEnemies.size(); i++)
        {
            weights[i] = allEnemies.get(i).getWeight(instance, player);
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
