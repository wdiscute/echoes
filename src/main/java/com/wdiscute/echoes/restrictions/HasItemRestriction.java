package com.wdiscute.echoes.restrictions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.builder.BuilderField;
import com.wdiscute.echoes.registry.ECRestrictions;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class HasItemRestriction extends Restriction
{
    public static final MapCodec<HasItemRestriction> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(o -> o.item),
                    Codec.INT.optionalFieldOf("count", 1).forGetter(o -> o.count)
            ).apply(instance, HasItemRestriction::new));

    private final Item item;
    private final int count;

    //used by the registry
    public HasItemRestriction()
    {
        this(Items.ECHO_SHARD, 1);
    }

    public HasItemRestriction(Item item, int count)
    {
        this.item = item;
        this.count = count;
    }

    @Override
    public int adjustWeight(int currentChance, @Nullable TimelessInstance instance, @Nullable Player player, @Nullable Entity killedEntity)
    {
        if (player == null) return IMPOSSIBLE;

        if (player.getInventory().countItem(item) < count) return IMPOSSIBLE;

        return 0;
    }

    //null if there's no item with that id
    private @Nullable Restriction withItem(String text)
    {
        ResourceLocation id = ResourceLocation.tryParse(text);
        if (id == null) return null;
        if (!BuiltInRegistries.ITEM.containsKey(id)) return null;
        return new HasItemRestriction(BuiltInRegistries.ITEM.get(id), count);
    }

    @Override
    public Component getDefaultJeiText()
    {
        return Component.translatable("echoes.restriction.has_item", count, item.getDescription());
    }

    @Override
    public List<BuilderField<Restriction>> getBuilderFields()
    {
        return List.of(
                BuilderField.id("echoes.level_builder.item_label", BuiltInRegistries.ITEM.getKey(item).toString(), Registries.ITEM, this::withItem),
                BuilderField.number("echoes.level_builder.count_label", count, 1, 9999, o -> new HasItemRestriction(item, o)));
    }

    @Override
    public MapCodec<? extends Restriction> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<Restriction, Restriction> getRegistryHolder()
    {
        return ECRestrictions.HAS_ITEM;
    }
}
