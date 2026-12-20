package com.wdiscute.echoes.datagen;

import com.wdiscute.echoes.Echoes;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;
import net.neoforged.neoforge.common.loot.AddTableLootModifier;
import net.neoforged.neoforge.common.loot.LootTableIdCondition;

import java.util.concurrent.CompletableFuture;

public class DGECGlobalLootModifierProvider extends GlobalLootModifierProvider
{
    public DGECGlobalLootModifierProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries)
    {
        super(output, registries, Echoes.MOD_ID);
    }

    @Override
    protected void start()
    {
        //sculk spawn from mining sculk
        add("sculk_spawn_from_sculk", new AddTableLootModifier(
                new LootItemCondition[]{LootTableIdCondition.builder(Blocks.SCULK.getLootTable().location()).build()},
                DGECExtraLootTableProvider.SCULK_SPAWN_FROM_SCULK));
    }
}
