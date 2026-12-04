package com.wdiscute.echoes.datagen;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.Rarity;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.unique.EchoBladePerk;
import com.wdiscute.echoes.registry.*;
import com.wdiscute.echoes.timeless.TimelessEnemyEntry;
import com.wdiscute.echoes.timeless.TimelessLevelEntry;
import com.wdiscute.echoes.timeless.TimelessLootEntry;
import com.wdiscute.echoes.restrictions.DepthRestriction;
import com.wdiscute.echoes.perk.PerkInstance;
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
                                new TimelessLevelEntry(Echoes.rl("timeless/starter"), 10, Integer.MAX_VALUE, List.of(new DepthRestriction(-1, -1))),

                                //arenas
                                new TimelessLevelEntry(Echoes.rl("timeless/first"), 10, Integer.MAX_VALUE, List.of(new DepthRestriction(0, Integer.MAX_VALUE))),
                                new TimelessLevelEntry(Echoes.rl("timeless/second"), 10, Integer.MAX_VALUE, List.of(new DepthRestriction(0, Integer.MAX_VALUE))),
                                new TimelessLevelEntry(Echoes.rl("timeless/third"), 10, Integer.MAX_VALUE, List.of(new DepthRestriction(0, Integer.MAX_VALUE))),
                                new TimelessLevelEntry(Echoes.rl("timeless/forth"), 10, Integer.MAX_VALUE, List.of(new DepthRestriction(0, Integer.MAX_VALUE))),
                                new TimelessLevelEntry(Echoes.rl("timeless/fifth"), 10, Integer.MAX_VALUE, List.of(new DepthRestriction(0, Integer.MAX_VALUE))),
                                new TimelessLevelEntry(Echoes.rl("timeless/sixth"), 10, Integer.MAX_VALUE, List.of(new DepthRestriction(0, Integer.MAX_VALUE)))
                        )
                )
        );

        gen.addProvider(true,
                new DataEntryProvider.MultiEntry<>(output, ECDataEntries.PORTAL_SHAPES,
                        List.of(
                                Echoes.rl("textures/entity/portal/shapes/default.png")//,
                                //Echoes.rl("textures/entity/portal/shapes/variant_1.png"),
                                //Echoes.rl("textures/entity/portal/shapes/variant_2.png"),
                                //Echoes.rl("textures/entity/portal/shapes/variant_3.png"),
                                //Echoes.rl("textures/entity/portal/shapes/variant_4.png"),
                                //Echoes.rl("textures/entity/portal/shapes/variant_5.png"),
                                //Echoes.rl("textures/entity/portal/shapes/variant_6.png"),
                                //Echoes.rl("textures/entity/portal/shapes/variant_7.png"),
                                //Echoes.rl("textures/entity/portal/shapes/variant_8.png")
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
                new DataEntryProvider.MultiEntry<>(output, ECDataEntries.GROUND_MELEE_ENEMIES,
                        List.of(
                                new TimelessEnemyEntry(ECEntities.SCULKED.getId(),
                                        10, 1.3f, 0.5f, 1, List.of())


                        )
                )
        );

        gen.addProvider(true,
                new DataEntryProvider.MultiEntry<>(output, ECDataEntries.GROUND_RANGED_ENEMIES,
                        List.of(
                                new TimelessEnemyEntry(ECEntities.HOLLOWED.getId(),
                                        10, 1.3f, 0.5f, 1, List.of())


                        )
                )
        );

        gen.addProvider(true,
                new DataEntryProvider.MultiEntry<>(output, ECDataEntries.TIMELESS_LOOT,
                        List.of(
                                new TimelessLootEntry(new MaybeStack(Items.DIAMOND), Rarity.LEGENDARY, 2),
                                new TimelessLootEntry(new MaybeStack(Items.EMERALD), Rarity.EPIC, 2),
                                new TimelessLootEntry(new MaybeStack(Items.ECHO_SHARD), Rarity.EPIC, 2),
                                new TimelessLootEntry(new MaybeStack(Items.GOLD_INGOT), Rarity.RARE, 10),
                                new TimelessLootEntry(new MaybeStack(Items.IRON_INGOT), Rarity.UNCOMMON, 10),
                                new TimelessLootEntry(new MaybeStack(Items.COPPER_INGOT), Rarity.UNCOMMON, 10),
                                new TimelessLootEntry(new MaybeStack(Items.LAPIS_LAZULI), Rarity.COMMON, 15),
                                new TimelessLootEntry(new MaybeStack(Items.REDSTONE, 3), Rarity.COMMON, 15),
                                new TimelessLootEntry(new MaybeStack(ECItems.PRISMA_SHARD), Rarity.COMMON, 20)
                        )
                )
        );


        gen.addProvider(true,
                new DataEntryProvider.MultiEntry<>(output, ECDataEntries.CHEST_LOOT,
                        List.of(
                                new TimelessLootEntry(new MaybeStack(BuiltInRegistries.ITEM.getKey(Items.POTION), 1,
                                        DataComponentPatch.builder().set(DataComponents.POTION_CONTENTS,
                                                new PotionContents(Potions.HEALING)).build()), Rarity.COMMON, 20),

                                new TimelessLootEntry(new MaybeStack(ECItems.SCULK_SPAWN), Rarity.COMMON, 10),
                                new TimelessLootEntry(new MaybeStack(ECItems.HOLLOWED_SPINE), Rarity.COMMON, 10),
                                new TimelessLootEntry(new MaybeStack(ECItems.SCULKED_TEETH), Rarity.COMMON, 10),
                                new TimelessLootEntry(new MaybeStack(ECItems.ECHOING_MARROW), Rarity.COMMON, 10),
                                new TimelessLootEntry(new MaybeStack(ECItems.ROT_BRAIN), Rarity.COMMON, 50),


                                new TimelessLootEntry(new MaybeStack(ECItems.PRISMA_SHARD), Rarity.COMMON, 10),
                                new TimelessLootEntry(new MaybeStack(ECItems.LATTICE), Rarity.COMMON, 10),
                                new TimelessLootEntry(new MaybeStack(ECItems.LUCENT_SHARD), Rarity.COMMON, 10),
                                new TimelessLootEntry(new MaybeStack(ECItems.CRYSTAL_CORE), Rarity.COMMON, 10),
                                new TimelessLootEntry(new MaybeStack(ECItems.LUCENT_DIE), Rarity.COMMON, 50),


                                new TimelessLootEntry(new MaybeStack(ECItems.SOUL), Rarity.COMMON, 2000)
                        )
                )
        );
    }
}
