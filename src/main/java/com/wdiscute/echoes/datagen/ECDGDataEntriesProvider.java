package com.wdiscute.echoes.datagen;

import com.wdiscute.echoes.ECTags;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.unique.EchoBladePerk;
import com.wdiscute.echoes.registry.*;
import com.wdiscute.echoes.timeless.TimelessEnemyEntry;
import com.wdiscute.echoes.timeless.TimelessLevelEntry;
import com.wdiscute.echoes.timeless.TimelessLootEntry;
import com.wdiscute.echoes.timeless.type.DefaultTimelessType;
import com.wdiscute.echoes.timeless.type.TutorialTimelessType;
import com.wdiscute.echoes.restrictions.DepthRestriction;
import com.wdiscute.echoes.restrictions.KilledEntityRestriction;
import com.wdiscute.echoes.restrictions.Restriction;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.utils.EntryOrTag;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import com.wdiscute.utils.datagen.DataEntryProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class ECDGDataEntriesProvider
{
    public static void start(DataGenerator gen, PackOutput output, CompletableFuture<HolderLookup.Provider> lookup)
    {
        gen.addProvider(true,
                new DataEntryProvider<>(output, ECDataEntries.STARTER_ITEM, Echoes.rl("echo_blade"))
        );

        gen.addProvider(true,
                new DataEntryProvider.MultiEntry<>(output, ECDataEntries.TIMELESS_LEVELS,
                        List.of(
                                //starter
                                new TimelessLevelEntry(Echoes.rl("timeless/somewhere_in_between"), 10, List.of(new DepthRestriction(-1, -1)), new TutorialTimelessType()),

                                //arenas
                                new TimelessLevelEntry(Echoes.rl("timeless/the_outskirts"), 10, List.of(new DepthRestriction(0, Integer.MAX_VALUE)), new DefaultTimelessType()),
                                new TimelessLevelEntry(Echoes.rl("timeless/stairways"), 10, List.of(new DepthRestriction(0, Integer.MAX_VALUE)), new DefaultTimelessType()),
                                new TimelessLevelEntry(Echoes.rl("timeless/the_waning_crescent"), 10, List.of(new DepthRestriction(0, Integer.MAX_VALUE)), new DefaultTimelessType()),
                                new TimelessLevelEntry(Echoes.rl("timeless/hanging_reflections"), 10, List.of(new DepthRestriction(0, Integer.MAX_VALUE)), new DefaultTimelessType()),
                                new TimelessLevelEntry(Echoes.rl("timeless/lost_steps"), 10, List.of(new DepthRestriction(0, Integer.MAX_VALUE)), new DefaultTimelessType()),
                                new TimelessLevelEntry(Echoes.rl("timeless/split_paths"), 10, List.of(new DepthRestriction(0, Integer.MAX_VALUE)), new DefaultTimelessType())//,
                                //new TimelessLevelEntry(Echoes.rl("timeless/borrowed_time"), 10, List.of(new DepthRestriction(0, Integer.MAX_VALUE)), new DefaultTimelessType()),
                                //new TimelessLevelEntry(Echoes.rl("timeless/wandering_stars"), 10, List.of(new DepthRestriction(0, Integer.MAX_VALUE)), new DefaultTimelessType()),
                                //new TimelessLevelEntry(Echoes.rl("timeless/the_sleeping_giant"), 10, List.of(new DepthRestriction(0, Integer.MAX_VALUE)), new DefaultTimelessType()),
                                //new TimelessLevelEntry(Echoes.rl("timeless/fractured_light"), 10, List.of(new DepthRestriction(0, Integer.MAX_VALUE)), new DefaultTimelessType()),
                                //new TimelessLevelEntry(Echoes.rl("timeless/fallen_blades"), 10, List.of(new DepthRestriction(0, Integer.MAX_VALUE)), new DefaultTimelessType()),
                                //new TimelessLevelEntry(Echoes.rl("timeless/the_weeping_gardens"), 10, List.of(new DepthRestriction(0, Integer.MAX_VALUE)), new DefaultTimelessType()),

                                //boss arenas
                                //new TimelessLevelEntry(Echoes.rl("timeless/the_last_bough"), 0, List.of(), new DefaultTimelessType()),
                                //new TimelessLevelEntry(Echoes.rl("timeless/the_black_sun"), 0, List.of(), new DefaultTimelessType()),
                                //new TimelessLevelEntry(Echoes.rl("timeless/silent_choir"), 0, List.of(), new DefaultTimelessType()),
                                //new TimelessLevelEntry(Echoes.rl("timeless/suspended_bloom"), 0, List.of(), new DefaultTimelessType()),
                                //new TimelessLevelEntry(Echoes.rl("timeless/the_bound_forge"), 0, List.of(), new DefaultTimelessType())
                        )
                )
        );

        gen.addProvider(true,
                new DataEntryProvider.MultiEntry<>(output, ECDataEntries.PORTAL_SHAPES,
                        List.of(
                                Echoes.rl("textures/entity/portal/shapes/default.png")
                        )
                )
        );

        gen.addProvider(true,
                new DataEntryProvider.MultiEntry<>(output, ECDataEntries.SOULS,
                        List.of(
                                new Utils.Duo<>(Utils.rl("echoes", "hollowed"), 0.8f),
                                new Utils.Duo<>(Utils.rl("echoes", "sculked"), 0.8f)
                        )
                )
        );

        gen.addProvider(true,
                new DataEntryProvider.MultiEntry<>(output, ECDataEntries.DEFAULT_PERKS,
                        List.of(
                                new PerkInstance(ECPerks.SOUL_HEART)
                        )
                )
        );

        gen.addProvider(true,
                new DataEntryProvider.MultiEntry<>(output, ECDataEntries.GROUND_MELEE_ENEMIES,
                        List.of(
                                new TimelessEnemyEntry(ECEntities.SCULKED.getId(),
                                        10, 10f, 5f, 1, List.of())


                        )
                )
        );

        gen.addProvider(true,
                new DataEntryProvider.MultiEntry<>(output, ECDataEntries.GROUND_RANGED_ENEMIES,
                        List.of(
                                new TimelessEnemyEntry(ECEntities.HOLLOWED.getId(),
                                        10, 10f, 5f, 1, List.of())


                        )
                )
        );

        gen.addProvider(true,
                new DataEntryProvider.MultiEntry<>(output, ECDataEntries.FLYING_ENEMIES,
                        List.of(
                                new TimelessEnemyEntry(ECEntities.WATCHER.getId(),
                                        10, 10f, 5f, 1, List.of())


                        )
                )
        );

        KilledEntityRestriction killedBySculkRestriction = new KilledEntityRestriction(new EntryOrTag.Tag<>(ECTags.SCULK_ENEMIES));
        KilledEntityRestriction killedByPrismaRestriction = new KilledEntityRestriction(new EntryOrTag.Tag<>(ECTags.PRISMA_ENEMIES));
        gen.addProvider(true,
                new DataEntryProvider.MultiEntry<>(output, ECDataEntries.TIMELESS_LOOT,
                        List.of(
                                new TimelessLootEntry(new MaybeStack(Items.DIAMOND), 2, 1f, new DepthRestriction(5)),
                                new TimelessLootEntry(new MaybeStack(Items.EMERALD), 2, 1f, new DepthRestriction(4)),
                                new TimelessLootEntry(new MaybeStack(Items.ECHO_SHARD), 2, 1f),
                                new TimelessLootEntry(new MaybeStack(Items.GOLD_INGOT), 10, 1f),
                                new TimelessLootEntry(new MaybeStack(Items.IRON_INGOT), 10, 1f),
                                new TimelessLootEntry(new MaybeStack(Items.COPPER_INGOT), 10, 1f),
                                new TimelessLootEntry(new MaybeStack(Items.LAPIS_LAZULI), 15, 1f),
                                new TimelessLootEntry(new MaybeStack(Items.REDSTONE, 3), 15, 1f),

                                //sculk, only from sculk enemies
                                new TimelessLootEntry(new MaybeStack(ECItems.SCULK_SPAWN), 10, 0.5f, killedBySculkRestriction),
                                new TimelessLootEntry(new MaybeStack(ECItems.HOLLOWED_SPINE), 10, killedBySculkRestriction),
                                new TimelessLootEntry(new MaybeStack(ECItems.SCULKED_TEETH), 10, killedBySculkRestriction),
                                new TimelessLootEntry(new MaybeStack(ECItems.ECHOING_MARROW), 10, killedBySculkRestriction),
                                new TimelessLootEntry(new MaybeStack(ECItems.ROT_BRAIN), 3, killedBySculkRestriction),
                                new TimelessLootEntry(new MaybeStack(ECBlocks.SCULK_TENDRIL.get().asItem()), 10, killedBySculkRestriction),

                                //prisma, only from prisma enemies
                                new TimelessLootEntry(new MaybeStack(ECItems.PRISMA_SHARD), 20, 0.5f, killedByPrismaRestriction),
                                new TimelessLootEntry(new MaybeStack(ECItems.LATTICE), 10, killedByPrismaRestriction),
                                new TimelessLootEntry(new MaybeStack(ECItems.LUCENT_SHARD), 10, killedByPrismaRestriction),
                                new TimelessLootEntry(new MaybeStack(ECItems.CRYSTAL_CORE), 10, killedByPrismaRestriction),
                                new TimelessLootEntry(new MaybeStack(ECItems.LUCENT_DIE), 3, killedByPrismaRestriction)
                        )
                )
        );


        gen.addProvider(true,
                new DataEntryProvider.MultiEntry<>(output, ECDataEntries.CHEST_LOOT,
                        List.of(
                                new TimelessLootEntry(new MaybeStack(BuiltInRegistries.ITEM.getKey(Items.POTION), 1,
                                        DataComponentPatch.builder().set(DataComponents.POTION_CONTENTS,
                                                new PotionContents(Potions.HEALING)).build()), 20, 0f),

                                new TimelessLootEntry(new MaybeStack(ECItems.SCULK_SPAWN), 10, 0f),
                                new TimelessLootEntry(new MaybeStack(ECItems.HOLLOWED_SPINE), 10, 0f),
                                new TimelessLootEntry(new MaybeStack(ECItems.SCULKED_TEETH), 10, 0f),
                                new TimelessLootEntry(new MaybeStack(ECItems.ECHOING_MARROW), 10, 0f),
                                new TimelessLootEntry(new MaybeStack(ECItems.ROT_BRAIN), 50, 0f),
                                new TimelessLootEntry(new MaybeStack(ECBlocks.SCULK_TENDRIL.get().asItem()), 10, 0f),


                                new TimelessLootEntry(new MaybeStack(ECItems.PRISMA_SHARD), 10, 0f),
                                new TimelessLootEntry(new MaybeStack(ECItems.LATTICE), 10, 0f),
                                new TimelessLootEntry(new MaybeStack(ECItems.LUCENT_SHARD), 10, 0f),
                                new TimelessLootEntry(new MaybeStack(ECItems.CRYSTAL_CORE), 10, 0f),
                                new TimelessLootEntry(new MaybeStack(ECItems.LUCENT_DIE), 50, 0f),


                                new TimelessLootEntry(new MaybeStack(ECItems.SOUL), 2000, 0f)
                        )
                )
        );
    }
}
