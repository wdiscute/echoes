package com.wdiscute.echoes.restrictions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.builder.BuilderField;
import com.wdiscute.echoes.registry.ECRestrictions;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ChanceRestriction extends Restriction
{
    public static final MapCodec<ChanceRestriction> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.FLOAT.fieldOf("chance").forGetter(o -> o.chance)
            ).apply(instance, ChanceRestriction::new));

    //0 to 1
    private final float chance;

    public ChanceRestriction()
    {
        this(1);
    }

    public ChanceRestriction(float chance)
    {
        this.chance = chance;
    }

    @Override
    public int adjustWeight(int currentChance, @Nullable TimelessInstance instance, @Nullable Player player, @Nullable Entity killedEntity)
    {
        if (player == null) return IMPOSSIBLE;

        //failed the roll
        if (player.getRandom().nextFloat() >= chance) return IMPOSSIBLE;

        return 0;
    }

    @Override
    public List<BuilderField<Restriction>> getBuilderFields()
    {
        return List.of(BuilderField.number("echoes.level_builder.chance_label", Math.round(chance * 100), 0, 100, o -> new ChanceRestriction(o / 100f)));
    }

    @Override
    public MapCodec<? extends Restriction> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<Restriction, Restriction> getRegistryHolder()
    {
        return ECRestrictions.CHANCE;
    }
}
