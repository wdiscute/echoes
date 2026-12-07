package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.upgrades.BlacksmithTrade;
import com.wdiscute.utils.Utils;
import net.mcexpanded.fancytabsections.FancyTabSections;
import net.mcexpanded.fancytabsections.Section.SectionColored;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;

import java.util.ArrayList;
import java.util.List;

public interface ECCreativeModeTabs
{
    static void register(IEventBus bus)
    {
        ResourceLocation echoes = Echoes.rl("echoes");
        FancyTabSections.registerCreativeModeTab(bus, echoes, ECItems.ECHO_BLADE);

        //general stuff
        FancyTabSections.addSection(echoes,
                new SectionColored(Echoes.rl("general"))
                        .setBannerColor(0xff344545)

                        .add(ECBlocks.PORTAL)
                        .add(ECBlocks.TIMELESS_MARKER)
                        .add(ECBlocks.FLOATER)
                        .add(ECBlocks.DISPLAY)
                        .add(ECBlocks.UPGRADER)
                        .add(ECItems.SOUL_HEART_CONTAINER)
                        .add(ECBlocks.CASKET)
        );

        FancyTabSections.addSection(echoes,
                new SectionColored(Echoes.rl("blacksmith_trades"))
                        .setBannerColor(0xff344545)

                        .add((registryAccess) ->
                        {
                            List<ItemStack> stacks = new ArrayList<>();

                            //add all items of all rarities from all trades
                            Registry<BlacksmithTrade> registry = registryAccess.registryOrThrow(Echoes.BLACKSMITH_TRADE_KEY);
                            for (BlacksmithTrade trade : registry)
                                for (BlacksmithTrade.Entry entry : trade.entries())
                                {
                                    ItemStack stack = entry.item().toStack();
                                    if (trade.hasUpgrades())
                                        stack.set(ECDataComponents.TRADE_INFO.get(), new Utils.Duo<>(entry.rarity(), registry.getKey(trade)));
                                    stacks.add(stack);
                                }

                            return stacks;
                        })
        );

        FancyTabSections.addSection(echoes,
                new SectionColored(Echoes.rl("materials"))
                        .setBannerColor(0xff344545)

                        .add(ECItems.SCULK_SPAWN)
                        .add(ECItems.HOLLOWED_SPINE)
                        .add(ECItems.SCULKED_TEETH)
                        .add(ECBlocks.SCULK_TENDRIL)
                        .add(ECItems.ECHOING_MARROW)
                        .add(ECItems.ROT_BRAIN)
                        .add(Items.AIR)
                        .add(Items.AIR)
                        .add(Items.AIR)

                        .add(ECItems.PRISMA_SHARD)
                        .add(ECItems.LATTICE)
                        .add(ECItems.LUCENT_SHARD)
                        .add(ECItems.CRYSTAL_CORE)
                        .add(ECItems.LUCENT_DIE)
        );

        FancyTabSections.addSection(echoes,
                new SectionColored(Echoes.rl("spawn_eggs"))
                        .setBannerColor(0xff344545)

                        .add(ECItems.SCULKED_SPAWN_EGG)
                        .add(ECItems.HOLLOWED_SPAWN_EGG)
                        .add(ECItems.SCULKED_TRADER_SPAWN_EGG)
                        .add(Items.AIR)
                        .add(Items.AIR)
                        .add(Items.AIR)
                        .add(Items.AIR)
                        .add(Items.AIR)
                        .add(Items.AIR)

                        .add(ECItems.WATCHER_SPAWN_EGG)
        );

        FancyTabSections.addSection(echoes,
                new SectionColored(Echoes.rl("sculk"))
                        .setBannerColor(0xff344545)

                        .add(Blocks.SCULK)
                        .add(ECBlocks.SCULK_TENDRIL)
                        .add(ECBlocks.SCULK_PILLAR)
                        .add(ECBlocks.SCULK_SLAB)

                        .add(Items.AIR)
                        .add(Items.AIR)
                        .add(Items.AIR)
                        .add(Items.AIR)
                        .add(Items.AIR)


                        .add(ECBlocks.SCULKED_DEEPSLATE)
                        .add(ECBlocks.SCULKED_DEEPSLATE_STAIRS)
                        .add(ECBlocks.SCULKED_DEEPSLATE_SLAB)
                        .add(ECBlocks.SCULKED_DEEPSLATE_WALL)

                        .add(Items.AIR)

                        .add(ECBlocks.SCULKED_DEEPSLATE_BRICKS_WALL)
                        .add(ECBlocks.SCULKED_DEEPSLATE_BRICKS_SLAB)
                        .add(ECBlocks.SCULKED_DEEPSLATE_BRICKS_STAIRS)
                        .add(ECBlocks.SCULKED_DEEPSLATE_BRICKS)


        );

        FancyTabSections.addSection(echoes,
                new SectionColored(Echoes.rl("prisma"))
                        .setBannerColor(0xff344545)

                        .add(ECBlocks.GLEEMSLATE)
                        .add(ECBlocks.GLEEMSLATE_SLAB)
                        .add(ECBlocks.GLEEMSLATE_STAIRS)
                        .add(ECBlocks.GLEEMSLATE_WALL)
                        .add(Items.AIR)
                        .add(ECBlocks.CUT_GLEEMSLATE_WALL)
                        .add(ECBlocks.CUT_GLEEMSLATE_STAIRS)
                        .add(ECBlocks.CUT_GLEEMSLATE_SLAB)
                        .add(ECBlocks.CUT_GLEEMSLATE)

                        .add(ECBlocks.GLEEMSLATE_TILES)
                        .add(ECBlocks.GLEEMSLATE_TILES_SLAB)
                        .add(ECBlocks.GLEEMSLATE_TILES_STAIRS)
                        .add(ECBlocks.GLEEMSLATE_TILES_WALL)
                        .add(Items.AIR)
                        .add(ECBlocks.GLEEMSLATE_BRICKS_WALL)
                        .add(ECBlocks.GLEEMSLATE_BRICKS_STAIRS)
                        .add(ECBlocks.GLEEMSLATE_BRICKS_SLAB)
                        .add(ECBlocks.GLEEMSLATE_BRICKS)

                        .add(Items.AIR)
                        .add(ECBlocks.GLEEMSLATE_GRASS)
                        .add(ECBlocks.CHISELED_GLEEMSLATE)
                        .add(Items.AIR)
                        .add(ECBlocks.PRISMA_PANE)
                        .add(Items.AIR)
                        .add(ECBlocks.GLEEMSLATE_PILLAR)
                        .add(ECBlocks.TRIMMED_GLEEMSLATE)
                        .add(Items.AIR)
        );
    }
}
