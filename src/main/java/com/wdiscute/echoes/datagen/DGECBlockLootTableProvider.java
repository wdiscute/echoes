package com.wdiscute.echoes.datagen;

import com.wdiscute.echoes.blocks.GleemslateBlock;
import com.wdiscute.echoes.registry.ECBlocks;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyExplosionDecay;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class DGECBlockLootTableProvider extends BlockLootSubProvider
{
    protected DGECBlockLootTableProvider(HolderLookup.Provider registries)
    {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate()
    {
        dropSelf(ECBlocks.PORTAL.get());
        dropSelf(ECBlocks.PRISMA_STORAGE.get());
        dropSelf(ECBlocks.EMPTY_SOUL_LANTERN.get());

        //silk touch only, like glass panes
        dropWhenSilkTouch(ECBlocks.PRISMA_PANE.get());
        dropWhenSilkTouch(ECBlocks.PRISMA_BLOCK.get());
        dropSelf(ECBlocks.PRISMA_LANTERN.get());
        dropSelf(ECBlocks.PRISMA_LAMP.get());

        dropSelf(ECBlocks.GLEEMSLATE_PILLAR.get());
        dropSelf(ECBlocks.TRIMMED_GLEEMSLATE.get());
        dropSelf(ECBlocks.CHISELED_GLEEMSLATE.get());

        //drops gleemslate without silk touch, like grass blocks drop dirt
        add(ECBlocks.GLEEMSLATE_GRASS.get(), b -> createSingleItemTableWithSilkTouch(b, ECBlocks.GLEEMSLATE.get()));
        add(ECBlocks.GLEEMSLATE_GRASS_SLAB.get(), b -> createGrassSlabTable(b, ECBlocks.GLEEMSLATE_SLAB.get()));

        dropSelf(ECBlocks.GLEEMSLATE.get());
        dropSelf(ECBlocks.GLEEMSLATE_STAIRS.get());
        add(ECBlocks.GLEEMSLATE_SLAB.get(), this::createSlabItemTable);
        dropSelf(ECBlocks.GLEEMSLATE_WALL.get());

        dropSelf(ECBlocks.CUT_GLEEMSLATE.get());
        dropSelf(ECBlocks.CUT_GLEEMSLATE_STAIRS.get());
        add(ECBlocks.CUT_GLEEMSLATE_SLAB.get(), this::createSlabItemTable);
        dropSelf(ECBlocks.CUT_GLEEMSLATE_WALL.get());

        dropSelf(ECBlocks.GLEEMSLATE_TILES.get());
        dropSelf(ECBlocks.GLEEMSLATE_TILES_STAIRS.get());
        add(ECBlocks.GLEEMSLATE_TILES_SLAB.get(), this::createSlabItemTable);
        dropSelf(ECBlocks.GLEEMSLATE_TILES_WALL.get());

        dropSelf(ECBlocks.GLEEMSLATE_BRICKS.get());
        dropSelf(ECBlocks.GLEEMSLATE_BRICKS_STAIRS.get());
        add(ECBlocks.GLEEMSLATE_BRICKS_SLAB.get(), this::createSlabItemTable);
        dropSelf(ECBlocks.GLEEMSLATE_BRICKS_WALL.get());

        dropSelf(ECBlocks.SCULKED_DEEPSLATE.get());
        dropSelf(ECBlocks.SCULKED_DEEPSLATE_STAIRS.get());
        add(ECBlocks.SCULKED_DEEPSLATE_SLAB.get(), this::createSlabItemTable);
        dropSelf(ECBlocks.SCULKED_DEEPSLATE_WALL.get());

        dropSelf(ECBlocks.SCULKED_DEEPSLATE_BRICKS.get());
        dropSelf(ECBlocks.SCULKED_DEEPSLATE_BRICKS_STAIRS.get());
        add(ECBlocks.SCULKED_DEEPSLATE_BRICKS_SLAB.get(), this::createSlabItemTable);
        dropSelf(ECBlocks.SCULKED_DEEPSLATE_BRICKS_WALL.get());

        add(ECBlocks.SCULK_SLAB.get(), this::createSlabItemTable);
        dropSelf(ECBlocks.SCULK_PILLAR.get());
        dropSelf(ECBlocks.SCULK_LANTERN.get());
        dropSelf(ECBlocks.SCULK_LAMP.get());

        //shears only, like vines
        add(ECBlocks.SCULK_TENDRIL.get(), createShearsOnlyDrop(ECBlocks.SCULK_TENDRIL.get()));
    }

    //2 when it's a double slab
    private LootTable.Builder createGrassSlabTable(Block slab, Block withoutSilkTouch)
    {
        return LootTable.lootTable().withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(slab)
                        .when(hasSilkTouch())
                        .otherwise(LootItem.lootTableItem(withoutSilkTouch)))
                .apply(SetItemCountFunction.setCount(ConstantValue.exactly(2))
                        .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(slab)
                                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(SlabBlock.TYPE, SlabType.DOUBLE))))
                .apply(ApplyExplosionDecay.explosionDecay()));
    }

    @Override
    protected Iterable<Block> getKnownBlocks()
    {
        List<Block> list = new ArrayList<>();

        list.add(ECBlocks.PORTAL.get());
        list.add(ECBlocks.PRISMA_STORAGE.get());
        list.add(ECBlocks.EMPTY_SOUL_LANTERN.get());

        list.add(ECBlocks.PRISMA_BLOCK.get());
        list.add(ECBlocks.PRISMA_PANE.get());
        list.add(ECBlocks.PRISMA_LANTERN.get());
        list.add(ECBlocks.PRISMA_LAMP.get());

        list.add(ECBlocks.GLEEMSLATE_PILLAR.get());
        list.add(ECBlocks.TRIMMED_GLEEMSLATE.get());
        list.add(ECBlocks.CHISELED_GLEEMSLATE.get());
        list.add(ECBlocks.GLEEMSLATE_GRASS.get());
        list.add(ECBlocks.GLEEMSLATE_GRASS_SLAB.get());

        list.add(ECBlocks.GLEEMSLATE.get());
        list.add(ECBlocks.GLEEMSLATE_STAIRS.get());
        list.add(ECBlocks.GLEEMSLATE_SLAB.get());
        list.add(ECBlocks.GLEEMSLATE_WALL.get());

        list.add(ECBlocks.CUT_GLEEMSLATE.get());
        list.add(ECBlocks.CUT_GLEEMSLATE_STAIRS.get());
        list.add(ECBlocks.CUT_GLEEMSLATE_SLAB.get());
        list.add(ECBlocks.CUT_GLEEMSLATE_WALL.get());

        list.add(ECBlocks.GLEEMSLATE_TILES.get());
        list.add(ECBlocks.GLEEMSLATE_TILES_STAIRS.get());
        list.add(ECBlocks.GLEEMSLATE_TILES_SLAB.get());
        list.add(ECBlocks.GLEEMSLATE_TILES_WALL.get());

        list.add(ECBlocks.GLEEMSLATE_BRICKS.get());
        list.add(ECBlocks.GLEEMSLATE_BRICKS_STAIRS.get());
        list.add(ECBlocks.GLEEMSLATE_BRICKS_SLAB.get());
        list.add(ECBlocks.GLEEMSLATE_BRICKS_WALL.get());

        list.add(ECBlocks.SCULKED_DEEPSLATE.get());
        list.add(ECBlocks.SCULKED_DEEPSLATE_STAIRS.get());
        list.add(ECBlocks.SCULKED_DEEPSLATE_SLAB.get());
        list.add(ECBlocks.SCULKED_DEEPSLATE_WALL.get());

        list.add(ECBlocks.SCULKED_DEEPSLATE_BRICKS.get());
        list.add(ECBlocks.SCULKED_DEEPSLATE_BRICKS_STAIRS.get());
        list.add(ECBlocks.SCULKED_DEEPSLATE_BRICKS_SLAB.get());
        list.add(ECBlocks.SCULKED_DEEPSLATE_BRICKS_WALL.get());


        list.add(ECBlocks.SCULK_SLAB.get());
        list.add(ECBlocks.SCULK_PILLAR.get());
        list.add(ECBlocks.SCULK_LANTERN.get());
        list.add(ECBlocks.SCULK_LAMP.get());
        list.add(ECBlocks.SCULK_TENDRIL.get());


        return list::iterator;
    }
}
