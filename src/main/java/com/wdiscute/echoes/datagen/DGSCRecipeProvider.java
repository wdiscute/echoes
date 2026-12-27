package com.wdiscute.echoes.datagen;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.echoes.registry.ECItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class DGSCRecipeProvider extends RecipeProvider
{
    public DGSCRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries)
    {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output)
    {
        //gleemslate, 8 stone around a prisma shard
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ECBlocks.GLEEMSLATE, 8)
                .define('S', Items.STONE)
                .define('P', ECItems.PRISMA_SHARD)
                .pattern("SSS")
                .pattern("SPS")
                .pattern("SSS")
                .unlockedBy(getHasName(ECItems.PRISMA_SHARD), has(ECItems.PRISMA_SHARD))
                .save(output, Echoes.rl("gleemslate"));

        //gleemslate grass
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, ECBlocks.GLEEMSLATE_GRASS)
                .requires(Items.GRASS_BLOCK)
                .requires(ECBlocks.GLEEMSLATE)
                .unlockedBy(getHasName(ECBlocks.GLEEMSLATE), has(ECBlocks.GLEEMSLATE))
                .save(output, Echoes.rl("gleemslate_grass"));

        //gleemslate grass slab
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ECBlocks.GLEEMSLATE_GRASS_SLAB, 6)
                .define('#', ECBlocks.GLEEMSLATE_GRASS)
                .pattern("###")
                .unlockedBy(getHasName(ECBlocks.GLEEMSLATE_GRASS), has(ECBlocks.GLEEMSLATE_GRASS))
                .save(output, Echoes.rl("gleemslate_grass_slab"));

        //prisma block, glass with 4 prisma shards around it
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ECBlocks.PRISMA_BLOCK)
                .define('P', ECItems.PRISMA_SHARD)
                .define('G', Items.GLASS)
                .pattern(" P ")
                .pattern("PGP")
                .pattern(" P ")
                .unlockedBy(getHasName(ECItems.PRISMA_SHARD), has(ECItems.PRISMA_SHARD))
                .save(output, Echoes.rl("prisma_block"));

        //prisma pane, glass pane with 4 prisma shards around it
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ECBlocks.PRISMA_PANE)
                .define('P', ECItems.PRISMA_SHARD)
                .define('G', Items.GLASS_PANE)
                .pattern(" P ")
                .pattern("PGP")
                .pattern(" P ")
                .unlockedBy(getHasName(ECItems.PRISMA_SHARD), has(ECItems.PRISMA_SHARD))
                .save(output, Echoes.rl("prisma_pane"));

        //prisma lantern, lantern shape with a prisma pane in the middle and gleemslate at the bottom
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ECBlocks.PRISMA_LANTERN)
                .define('N', Items.IRON_NUGGET)
                .define('P', ECBlocks.PRISMA_PANE)
                .define('G', ECBlocks.GLEEMSLATE)
                .pattern(" N ")
                .pattern("NPN")
                .pattern("NGN")
                .unlockedBy(getHasName(ECBlocks.PRISMA_PANE), has(ECBlocks.PRISMA_PANE))
                .save(output, Echoes.rl("prisma_lantern"));

        //prisma lamp, prisma block with 4 gleemslate bricks around it
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ECBlocks.PRISMA_LAMP)
                .define('G', ECBlocks.GLEEMSLATE_BRICKS)
                .define('P', ECBlocks.PRISMA_BLOCK)
                .pattern(" G ")
                .pattern("GPG")
                .pattern(" G ")
                .unlockedBy(getHasName(ECBlocks.PRISMA_BLOCK), has(ECBlocks.PRISMA_BLOCK))
                .save(output, Echoes.rl("prisma_lamp"));

        //gleemslate > gleemslate bricks > cut gleemslate > gleemslate tiles
        //same idea as stone > stone bricks, each 2x2 makes 4 of the next
        square(output, ECBlocks.GLEEMSLATE_BRICKS, ECBlocks.GLEEMSLATE);
        square(output, ECBlocks.CUT_GLEEMSLATE, ECBlocks.GLEEMSLATE_BRICKS);
        square(output, ECBlocks.GLEEMSLATE_TILES, ECBlocks.CUT_GLEEMSLATE);

        //pillars, 2 stacked blocks like the quartz pillar
        stacked(output, ECBlocks.GLEEMSLATE_PILLAR, ECBlocks.GLEEMSLATE, 2);
        stacked(output, ECBlocks.TRIMMED_GLEEMSLATE, ECBlocks.CUT_GLEEMSLATE, 2);

        //chiseled, 2 stacked slabs like chiseled deepslate
        stacked(output, ECBlocks.CHISELED_GLEEMSLATE, ECBlocks.GLEEMSLATE_SLAB, 1);

        //stairs, slabs and walls
        family(output, ECBlocks.GLEEMSLATE, ECBlocks.GLEEMSLATE_STAIRS, ECBlocks.GLEEMSLATE_SLAB, ECBlocks.GLEEMSLATE_WALL);
        family(output, ECBlocks.CUT_GLEEMSLATE, ECBlocks.CUT_GLEEMSLATE_STAIRS, ECBlocks.CUT_GLEEMSLATE_SLAB, ECBlocks.CUT_GLEEMSLATE_WALL);
        family(output, ECBlocks.GLEEMSLATE_BRICKS, ECBlocks.GLEEMSLATE_BRICKS_STAIRS, ECBlocks.GLEEMSLATE_BRICKS_SLAB, ECBlocks.GLEEMSLATE_BRICKS_WALL);
        family(output, ECBlocks.GLEEMSLATE_TILES, ECBlocks.GLEEMSLATE_TILES_STAIRS, ECBlocks.GLEEMSLATE_TILES_SLAB, ECBlocks.GLEEMSLATE_TILES_WALL);


        //stonecutter, any full gleemslate block can be cut into any other gleemslate block
        List<ItemLike> fullBlocks = List.of(
                ECBlocks.GLEEMSLATE,
                ECBlocks.GLEEMSLATE_BRICKS,
                ECBlocks.CUT_GLEEMSLATE,
                ECBlocks.GLEEMSLATE_TILES,
                ECBlocks.GLEEMSLATE_PILLAR,
                ECBlocks.TRIMMED_GLEEMSLATE,
                ECBlocks.CHISELED_GLEEMSLATE
        );

        List<ItemLike> stairsAndWalls = List.of(
                ECBlocks.GLEEMSLATE_STAIRS, ECBlocks.GLEEMSLATE_WALL,
                ECBlocks.GLEEMSLATE_BRICKS_STAIRS, ECBlocks.GLEEMSLATE_BRICKS_WALL,
                ECBlocks.CUT_GLEEMSLATE_STAIRS, ECBlocks.CUT_GLEEMSLATE_WALL,
                ECBlocks.GLEEMSLATE_TILES_STAIRS, ECBlocks.GLEEMSLATE_TILES_WALL
        );

        List<ItemLike> slabs = List.of(
                ECBlocks.GLEEMSLATE_SLAB,
                ECBlocks.GLEEMSLATE_BRICKS_SLAB,
                ECBlocks.CUT_GLEEMSLATE_SLAB,
                ECBlocks.GLEEMSLATE_TILES_SLAB
        );

        stonecuttingGroup(output, fullBlocks, stairsAndWalls, slabs);


        //sculked deepslate, sculk spawn and deepslate together
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, ECBlocks.SCULKED_DEEPSLATE)
                .requires(ECItems.SCULK_SPAWN)
                .requires(Items.DEEPSLATE)
                .unlockedBy(getHasName(ECItems.SCULK_SPAWN), has(ECItems.SCULK_SPAWN))
                .save(output, Echoes.rl("sculked_deepslate"));

        //sculk lantern, lantern shape with sculk spawn in the middle and sculked deepslate at the bottom
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ECBlocks.SCULK_LANTERN)
                .define('N', Items.IRON_NUGGET)
                .define('S', ECItems.SCULK_SPAWN)
                .define('D', ECBlocks.SCULKED_DEEPSLATE)
                .pattern(" N ")
                .pattern("NSN")
                .pattern("NDN")
                .unlockedBy(getHasName(ECItems.SCULK_SPAWN), has(ECItems.SCULK_SPAWN))
                .save(output, Echoes.rl("sculk_lantern"));

        //sculk lamp, sculk spawn with 4 polished deepslate around it
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ECBlocks.SCULK_LAMP)
                .define('D', Items.POLISHED_DEEPSLATE)
                .define('S', ECItems.SCULK_SPAWN)
                .pattern(" D ")
                .pattern("DSD")
                .pattern(" D ")
                .unlockedBy(getHasName(ECItems.SCULK_SPAWN), has(ECItems.SCULK_SPAWN))
                .save(output, Echoes.rl("sculk_lamp"));

        square(output, ECBlocks.SCULKED_DEEPSLATE_BRICKS, ECBlocks.SCULKED_DEEPSLATE);

        family(output, ECBlocks.SCULKED_DEEPSLATE, ECBlocks.SCULKED_DEEPSLATE_STAIRS, ECBlocks.SCULKED_DEEPSLATE_SLAB, ECBlocks.SCULKED_DEEPSLATE_WALL);
        family(output, ECBlocks.SCULKED_DEEPSLATE_BRICKS, ECBlocks.SCULKED_DEEPSLATE_BRICKS_STAIRS, ECBlocks.SCULKED_DEEPSLATE_BRICKS_SLAB, ECBlocks.SCULKED_DEEPSLATE_BRICKS_WALL);

        //sculk pillar, 2 stacked sculked deepslate like the gleemslate pillar
        stacked(output, ECBlocks.SCULK_PILLAR, ECBlocks.SCULKED_DEEPSLATE, 2);

        //sculk slab, 3 sculk pillars in a row
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ECBlocks.SCULK_SLAB, 6)
                .define('#', ECBlocks.SCULK_PILLAR)
                .pattern("###")
                .unlockedBy(getHasName(ECBlocks.SCULK_PILLAR), has(ECBlocks.SCULK_PILLAR))
                .save(output, Echoes.rl("sculk_slab"));

        stonecuttingGroup(output,
                List.of(ECBlocks.SCULKED_DEEPSLATE, ECBlocks.SCULKED_DEEPSLATE_BRICKS, ECBlocks.SCULK_PILLAR),
                List.of(
                        ECBlocks.SCULKED_DEEPSLATE_STAIRS, ECBlocks.SCULKED_DEEPSLATE_WALL,
                        ECBlocks.SCULKED_DEEPSLATE_BRICKS_STAIRS, ECBlocks.SCULKED_DEEPSLATE_BRICKS_WALL
                ),
                List.of(ECBlocks.SCULKED_DEEPSLATE_SLAB, ECBlocks.SCULKED_DEEPSLATE_BRICKS_SLAB, ECBlocks.SCULK_SLAB));
    }

    //every full block can be cut into every other full block, stair, wall and slab of the group
    private void stonecuttingGroup(RecipeOutput output, List<ItemLike> fullBlocks, List<ItemLike> stairsAndWalls, List<ItemLike> slabs)
    {
        for (ItemLike from : fullBlocks)
        {
            for (ItemLike result : fullBlocks)
                if (result != from)
                    stonecutting(output, from, result, 1);

            for (ItemLike result : stairsAndWalls)
                stonecutting(output, from, result, 1);

            //slabs give 2 like vanilla
            for (ItemLike result : slabs)
                stonecutting(output, from, result, 2);
        }
    }

    //2x2 of material makes 4
    private void square(RecipeOutput output, ItemLike result, ItemLike material)
    {
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, result, 4)
                .define('#', material)
                .pattern("##")
                .pattern("##")
                .unlockedBy(getHasName(material), has(material))
                .save(output, Echoes.rl(name(result)));
    }

    //2 material stacked on top of each other
    private void stacked(RecipeOutput output, ItemLike result, ItemLike material, int count)
    {
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, result, count)
                .define('#', material)
                .pattern("#")
                .pattern("#")
                .unlockedBy(getHasName(material), has(material))
                .save(output, Echoes.rl(name(result)));
    }

    private void family(RecipeOutput output, ItemLike base, ItemLike stairs, ItemLike slab, ItemLike wall)
    {
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, stairs, 4)
                .define('#', base)
                .pattern("#  ")
                .pattern("## ")
                .pattern("###")
                .unlockedBy(getHasName(base), has(base))
                .save(output, Echoes.rl(name(stairs)));

        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, slab, 6)
                .define('#', base)
                .pattern("###")
                .unlockedBy(getHasName(base), has(base))
                .save(output, Echoes.rl(name(slab)));

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, wall, 6)
                .define('#', base)
                .pattern("###")
                .pattern("###")
                .unlockedBy(getHasName(base), has(base))
                .save(output, Echoes.rl(name(wall)));
    }

    private void stonecutting(RecipeOutput output, ItemLike from, ItemLike result, int count)
    {
        SingleItemRecipeBuilder.stonecutting(Ingredient.of(from), RecipeCategory.BUILDING_BLOCKS, result, count)
                .unlockedBy(getHasName(from), has(from))
                .save(output, Echoes.rl(name(result) + "_from_" + name(from) + "_stonecutting"));
    }

    private static String name(ItemLike item)
    {
        return BuiltInRegistries.ITEM.getKey(item.asItem()).getPath();
    }
}
