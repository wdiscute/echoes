package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.blocks.marker.TimelessMarkerBlock;
import com.wdiscute.echoes.item.BlueprintItem;
import com.wdiscute.echoes.upgrades.BlacksmithEntry;
import net.mcexpanded.fancytabsections.FancyTabSections;
import net.mcexpanded.fancytabsections.Section.SectionColored;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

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
                        .add((registryAccess) -> Arrays.stream(TimelessMarkerBlock.Type.values()).map(TimelessMarkerBlock::makeStack).toList())
                        .add(ECBlocks.FLOATER)
                        .add(ECBlocks.GLEEMSLATE_ANVIL)
                        .add(ECItems.SOUL_HEART_CONTAINER)
                        .add(ECBlocks.CASKET)
                        .add(ECBlocks.PRISMA_STORAGE)
                        .add(ECItems.BUILDING_STICK)
                        .add(ECBlocks.RESONANCE_CRYSTAL)
                        .add(ECBlocks.PRISMA_BARRIER)
                        .add(ECBlocks.WISP_LANTERN)
                        .add(ECBlocks.EMPTY_SOUL_LANTERN)
        );

        FancyTabSections.addSection(echoes,
                new SectionColored(Echoes.rl("sculk"))
                        .setBannerColor(0xff344545)

                        .add(Blocks.SCULK)
                        .add(ECBlocks.SCULK_TENDRIL)
                        .add(ECBlocks.SCULK_PILLAR)
                        .add(ECBlocks.SCULK_SLAB)
                        .add(ECBlocks.SCULK_LANTERN)
                        .add(ECBlocks.SCULK_LAMP)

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

                        .add(ECBlocks.GLEEMSLATE_GRASS)
                        .add(ECBlocks.GLEEMSLATE_GRASS_SLAB)
                        .add(ECBlocks.CHISELED_GLEEMSLATE)
                        .add(ECBlocks.PRISMA_BLOCK)
                        .add(ECBlocks.PRISMA_PANE)
                        .add(ECBlocks.PRISMA_LANTERN)
                        .add(ECBlocks.PRISMA_LAMP)
                        .add(ECBlocks.GLEEMSLATE_PILLAR)
                        .add(ECBlocks.TRIMMED_GLEEMSLATE)
        );

        FancyTabSections.addSection(echoes,
                new SectionColored(Echoes.rl("blacksmith_trades"))
                        .setBannerColor(0xff344545)

                        .add((registryAccess) ->
                        {
                            List<ItemStack> stacks = new ArrayList<>();

                            //every rarity of every entry, then their blueprints
                            Registry<BlacksmithEntry> registry = registryAccess.registryOrThrow(Echoes.BLACKSMITH_ENTRY_KEY);
                            for (BlacksmithEntry entry : registry)
                                for (BlacksmithEntry.Tier tier : entry.tiers())
                                    stacks.add(BlacksmithEntry.makeStack(tier, registry.getKey(entry)));

                            for (BlacksmithEntry entry : registry)
                                stacks.add(BlueprintItem.create(registry.getKey(entry), entry));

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
                        .add(ECItems.DUMMY_SPAWN_EGG)
                        .add(Items.AIR)
                        .add(Items.AIR)
                        .add(Items.AIR)
                        .add(Items.AIR)
                        .add(Items.AIR)

                        .add(ECItems.WATCHER_SPAWN_EGG)
        );

        FancyTabSections.addSection(echoes,
                new SectionColored(Echoes.rl("potions"))
                        .setBannerColor(0xff344545)

                        .add((registryAccess) ->
                        {
                            List<ItemStack> stacks = new ArrayList<>();

                            //one row per effect, levels I to V then empty slots until the end of the row
                            for (Holder<MobEffect> effect : ECMobEffects.MOB_EFFECTS.getEntries())
                            {
                                for (int amplifier = 0; amplifier < 5; amplifier++)
                                    stacks.add(effectPotion(effect, amplifier));

                                for (int i = 0; i < 4; i++)
                                    stacks.add(ItemStack.EMPTY);
                            }

                            return stacks;
                        })
        );
    }

    //3 minute potion of one echoes effect
    static ItemStack effectPotion(Holder<MobEffect> effect, int amplifier)
    {
        ItemStack stack = new ItemStack(Items.POTION);
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.empty(),
                List.of(new MobEffectInstance(effect, 3600, amplifier))));
        stack.set(DataComponents.ITEM_NAME, Component.translatable("item.echoes.effect_potion",
                Component.translatable(effect.value().getDescriptionId())));
        return stack;
    }
}
