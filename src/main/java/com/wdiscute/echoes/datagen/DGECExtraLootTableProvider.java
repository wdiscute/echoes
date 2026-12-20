package com.wdiscute.echoes.datagen;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.registry.ECItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.function.BiConsumer;

public class DGECExtraLootTableProvider implements LootTableSubProvider
{
    public static final ResourceKey<LootTable> SCULK_SPAWN_FROM_SCULK = ResourceKey.create(Registries.LOOT_TABLE, Echoes.rl("blocks/sculk_spawn_from_sculk"));

    HolderLookup.Provider registries;

    public DGECExtraLootTableProvider(HolderLookup.Provider registries)
    {
        this.registries = registries;
    }

    @Override
    public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output)
    {
        //added to sculk drops, 5% chance up to 15% with fortune III
        output.accept(
                SCULK_SPAWN_FROM_SCULK,
                LootTable.lootTable()
                        .withPool(
                                LootPool.lootPool()
                                        .setRolls(ConstantValue.exactly(1.0F))
                                        .when(BonusLevelTableCondition.bonusLevelFlatChance(
                                                registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE),
                                                0.05F, 0.0833F, 0.1167F, 0.15F))
                                        .add(LootItem.lootTableItem(ECItems.SCULK_SPAWN))
                        )
        );
    }
}
