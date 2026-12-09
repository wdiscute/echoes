package com.wdiscute.echoes;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public interface ECTags
{
    TagKey<Block> SKIPS_SCULK_TRANSFORMATION = createBlock("skips_sculk_transformation");

    TagKey<Block> SUPPORTS_SCULK_TENDRIL = createBlock("supports_sculk_tendril");

    TagKey<Block> BREAKABLE_IN_TIMELESS = createBlock("breakable_in_timeless");

    TagKey<Item> REMOVED_ON_TIMELESS_EXIT = createItem("removed_on_timeless_exit");

    TagKey<EntityType<?>> PRISMA_ENEMIES = createEntity("prisma_enemies");

    TagKey<EntityType<?>> SCULK_ENEMIES = createEntity("sculk_enemies");



    static TagKey<Block> createBlock(String name)
    {
        return BlockTags.create(Echoes.rl(name));
    }

    static TagKey<Item> createItem(String name)
    {
        return ItemTags.create(Echoes.rl(name));
    }

    static TagKey<EntityType<?>> createEntity(String name)
    {
        return TagKey.create(Registries.ENTITY_TYPE, Echoes.rl(name));
    }

}
