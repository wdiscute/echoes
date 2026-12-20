package com.wdiscute.echoes.datagen;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.Rarity;
import com.wdiscute.echoes.forgeunlocks.DamageDealtForgeUnlock;
import com.wdiscute.echoes.forgeunlocks.DepthReachedForgeUnlock;
import com.wdiscute.echoes.forgeunlocks.ForgeUnlock;
import com.wdiscute.echoes.perk.unique.EchoBladePerk;
import com.wdiscute.echoes.perk.unique.QueensRequiemPerk;
import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECItems;
import com.wdiscute.echoes.registry.ECPerks;
import com.wdiscute.echoes.upgrades.BlacksmithEntry;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class DGECBlacksmithEntriesProvider extends DatapackBuiltinEntriesProvider
{
    public static final RegistrySetBuilder REGISTRY = new RegistrySetBuilder().add(Echoes.BLACKSMITH_ENTRY_KEY, DGECBlacksmithEntriesProvider::bootstrap);

    public DGECBlacksmithEntriesProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries)
    {
        super(output, registries, REGISTRY, Set.of(Echoes.MOD_ID, "minecraft"));
    }

    private static void bootstrap(BootstrapContext<BlacksmithEntry> context)
    {
        //
        //
        //,--.   ,--.  ,---.   ,--,--.  ,---.   ,---.  ,--,--,   ,---.
        //|  |.'.|  | | .-. : ' ,-.  | | .-. | | .-. | |      \ (  .-'
        //|   .'.   | \   --. \ '-'  | | '-' ' ' '-' ' |  ||  | .-'  `)
        //'--'   '--'  `----'  `--`--' |  |-'   `---'  `--''--' `----'
        //                             `--'

        //echo/prisma blade
        allRarities(context, ECItems.ECHO_BLADE.get(), List.of(),
                List.of(
                        new RaritifiedCost(ECItems.SCULKED_TEETH.get(), new RarityValues(1, 4, 32, 144, 576)),
                        new RaritifiedCost(ECItems.HOLLOWED_SPINE.get(), new RarityValues(0, 1, 4, 15, 88))
                ),

                new RaritifiedPerk(ECPerks.EXTRA_SCULK_DAMAGE,
                        new RarityValues(Perk.DAMAGE, 4F, 5F, 6F, 7F, 8F)),

                new RaritifiedPerk(ECPerks.EXTRA_DAMAGE_CONSUMES_SOULS,
                        new RarityValues(Perk.COST, 4f, 4f, 4f, 4f, 4f),
                        new RarityValues(Perk.DAMAGE, 4F, 6F, 8F, 10F, 12F)
                ),

                new RaritifiedPerk(ECPerks.ECHO_BLADE,
                        //flat damage echo
                        new RarityValues(EchoBladePerk.ECHO_DAMAGE, 4F, 5F, 6F, 7F, 8F),
                        //flat damage prisma
                        new RarityValues(EchoBladePerk.PRISMA_DAMAGE, 4F, 5F, 6F, 7F, 8F),

                        //echo extra damage when consuming soul
                        new RarityValues(EchoBladePerk.ECHO_EXTRA_DAMAGE, 4F, 6F, 8F, 10F, 12F),
                        //echo souls consumed
                        new RarityValues(EchoBladePerk.ECHO_SOULS_COST, 2F, 3F, 4F, 5F, 6F),

                        //extra souls gathered percentage
                        new RarityValues(EchoBladePerk.PRISMA_SOULS_PERCENTAGE, 0.6F, 0.8F, 1F, 1.2F, 2F),
                        //extra souls gathered flat
                        new RarityValues(EchoBladePerk.PRISMA_SOULS_FLAT, 0.5F, 1F, 1.5F, 2F, 5F)
                )
        );


        //
        //                         ,--. ,--.
        //  ,---.   ,---. ,--.,--. |  | |  |,-.
        // (  .-'  | .--' |  ||  | |  | |     /
        // .-'  `) \ `--. '  ''  ' |  | |  \  \
        // `----'   `---'  `----'  `--' `--'`--'
        // ,--.   ,--.  ,---.   ,--,--.  ,---.   ,---.  ,--,--,   ,---.
        // |  |.'.|  | | .-. : ' ,-.  | | .-. | | .-. | |      \ (  .-'
        // |   .'.   | \   --. \ '-'  | | '-' ' ' '-' ' |  ||  | .-'  `)
        // '--'   '--'  `----'  `--`--' |  |-'   `---'  `--''--' `----'
        //                              `--'


        //ramatra
        allRarities(context, ECItems.RAMATTRA.get(), List.of(new DepthReachedForgeUnlock(5)),
                List.of(
                        new RaritifiedCost(ECItems.SCULKED_TEETH.get(), new RarityValues(15, 88, 225, 690, 2025)),
                        new RaritifiedCost(ECItems.HOLLOWED_SPINE.get(), new RarityValues(1, 2, 6, 15, 144))
                ),

                new RaritifiedPerk(ECPerks.RAMATTRA,
                        new RarityValues(Perk.DAMAGE, 1, 2, 3, 4, 5)
                )
        );

        //queen's requiem
        allRarities(context, ECItems.QUEENS_REQUIEM.get(), List.of(new DepthReachedForgeUnlock(5)),
                List.of(
                        new RaritifiedCost(ECItems.LATTICE.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 2, 6, 15, 144)),
                        new RaritifiedCost(ECItems.LUCENT_DIE.get(), new RarityValues(1, 1, 1, 1, 1))
                ),

                new RaritifiedPerk(ECPerks.EXTRA_PRISMA_DAMAGE, new RarityValues(Perk.DAMAGE, 2, 3, 4, 5, 6)),
                new RaritifiedPerk(ECPerks.QUEENS_REQUIEM,
                        new RarityValues(Perk.COOLDOWN, 200, 200, 200, 200, 200),
                        new RarityValues(QueensRequiemPerk.CHARGES, 4, 4, 4, 4, 4)
                )
        );

        //queen's finale
        allRarities(context, ECItems.QUEENS_FINALE.get(), List.of(new DepthReachedForgeUnlock(10)),
                List.of(
                        new RaritifiedCost(ECItems.LATTICE.get(), new RarityValues(15, 88, 225, 690, 2025)),
                        new RaritifiedCost(ECItems.LUCENT_SHARD.get(), new RarityValues(2, 7, 21, 127, 457)),
                        new RaritifiedCost(ECItems.LUCENT_DIE.get(), new RarityValues(1, 1, 2, 3, 4))
                ),

                new RaritifiedPerk(ECPerks.EXTRA_PRISMA_DAMAGE, new RarityValues(Perk.DAMAGE, 4, 5, 6, 7, 8)),
                new RaritifiedPerk(ECPerks.QUEENS_FINALE,
                        //damage per lacerate stack consumed
                        new RarityValues(Perk.DAMAGE, 8, 8, 8, 8, 8)
                )
        );

        //the reaper
        allRarities(context, ECItems.REAPER.get(), List.of(),
                List.of(
                        new RaritifiedCost(ECBlocks.SCULK_TENDRIL.get().asItem(), new RarityValues(1, 4, 32, 144, 576)),
                        new RaritifiedCost(ECItems.ECHOING_MARROW.get(), new RarityValues(2, 7, 21, 127, 457)),
                        new RaritifiedCost(ECItems.ROT_BRAIN.get(), new RarityValues(1, 1, 1, 1, 1))
                ),

                new RaritifiedPerk(ECPerks.EXTRA_SCULK_DAMAGE, new RarityValues(Perk.DAMAGE, 3, 4, 5, 7, 10)),
                new RaritifiedPerk(ECPerks.EXTRA_SCULK_DAMAGE_ON_FESTER, new RarityValues(Perk.DAMAGE, 6, 8, 10, 15, 20)),
                new RaritifiedPerk(ECPerks.EXTRA_PERCENTAGE_SOULS, new RarityValues(Perk.VALUE, 2, 2.5f, 3, 3.5f, 4)),
                new RaritifiedPerk(ECPerks.REAPER,
                        //burst range in blocks
                        new RarityValues(Perk.RANGE, 5, 5, 5, 5, 5),
                        //fester ticks
                        new RarityValues(Perk.DURATION, 80, 100, 120, 140, 160)
                )
        );

        //gloombringer
        allRarities(context, ECItems.GLOOMBRINGER.get(), List.of(new DamageDealtForgeUnlock(ECDamageTypes.SCULK, 1000)),
                List.of(
                        new RaritifiedCost(ECItems.SCULKED_TEETH.get(), new RarityValues(1, 4, 32, 144, 576)),
                        new RaritifiedCost(ECItems.HOLLOWED_SPINE.get(), new RarityValues(0, 1, 4, 15, 88))
                ),

                new RaritifiedPerk(ECPerks.EXTRA_SCULK_DAMAGE, new RarityValues(Perk.DAMAGE, 12, 16, 20, 25, 30))
        );

        //rotdraw
        allRarities(context, ECItems.ROTDRAW.get(), List.of(new DepthReachedForgeUnlock(5)),
                List.of(
                        new RaritifiedCost(ECBlocks.SCULK_TENDRIL.get().asItem(), new RarityValues(1, 4, 32, 144, 576)),
                        new RaritifiedCost(ECItems.ECHOING_MARROW.get(), new RarityValues(2, 7, 21, 127, 457)),
                        new RaritifiedCost(ECItems.ROT_BRAIN.get(), new RarityValues(1, 1, 1, 1, 1))
                ),

                new RaritifiedPerk(ECPerks.EXTRA_SCULK_DAMAGE, new RarityValues(Perk.DAMAGE, 4, 6, 8, 10, 14)),
                new RaritifiedPerk(ECPerks.ROTDRAW,
                        //fester ticks
                        new RarityValues(Perk.DURATION, 80, 100, 120, 140, 160)
                )
        );

        //
        //                 ,--.
        //  ,---.  ,--.--. `--'  ,---.  ,--,--,--.  ,--,--.
        // | .-. | |  .--' ,--. (  .-'  |        | ' ,-.  |
        // | '-' ' |  |    |  | .-'  `) |  |  |  | \ '-'  |
        // |  |-'  `--'    `--' `----'  `--`--`--'  `--`--'
        // `--'
        // ,--.   ,--.  ,---.   ,--,--.  ,---.   ,---.  ,--,--,   ,---.
        // |  |.'.|  | | .-. : ' ,-.  | | .-. | | .-. | |      \ (  .-'
        // |   .'.   | \   --. \ '-'  | | '-' ' ' '-' ' |  ||  | .-'  `)
        // '--'   '--'  `----'  `--`--' |  |-'   `---'  `--''--' `----'
        //                              `--'

        //lucent will
        allRarities(context, ECItems.LUCENT_WILL.get(), List.of(new DamageDealtForgeUnlock(ECDamageTypes.PRISMA, 1000)),
                List.of(
                        new RaritifiedCost(ECItems.LUCENT_SHARD.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 4, 32, 144, 576))
                ),

                new RaritifiedPerk(ECPerks.EXTRA_PRISMA_DAMAGE, new RarityValues(Perk.DAMAGE, 4, 5, 6, 7, 8)),
                new RaritifiedPerk(ECPerks.EXTRA_DAMAGE_CONSUMES_SOULS,
                        //souls cost
                        new RarityValues(Perk.COST, 4f, 4f, 4f, 4f, 4f),
                        //extra damage
                        new RarityValues(Perk.DAMAGE, 4f, 5f, 6f, 7f, 10f)
                )
        );

        //time keeper
        allRarities(context, ECItems.TIME_KEEPER.get(), List.of(),
                List.of(
                        new RaritifiedCost(ECItems.PRISMA_SHARD.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 4, 32, 144, 576))
                ),

                new RaritifiedPerk(ECPerks.EXTRA_PHYSICAL_DAMAGE, new RarityValues(Perk.DAMAGE, 3, 4, 5, 6, 7)),
                new RaritifiedPerk(ECPerks.EXTRA_PRISMA_DAMAGE, new RarityValues(Perk.DAMAGE, 3, 4, 5, 6, 7))
        );

        //
        //
        // ,--,--. ,--.--. ,--,--,--.  ,---.  ,--.--.
        //' ,-.  | |  .--' |        | | .-. | |  .--'
        //\ '-'  | |  |    |  |  |  | ' '-' ' |  |
        // `--`--' `--'    `--`--`--'  `---'  `--'
        //

        allRarities(context, ECItems.TIMELOST_HELMET.get(), List.of(new DepthReachedForgeUnlock(10), new DamageDealtForgeUnlock(ECDamageTypes.PRISMA, 1000)),
                List.of(
                        new RaritifiedCost(ECItems.PRISMA_SHARD.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 4, 32, 144, 576))
                ),

                new RaritifiedPerk(ECPerks.FLAT_REDUCE_DAMAGE_TAKEN, new RarityValues(Perk.VALUE, 0.2f, 0.4f, 0.6f, 0.8f, 1f)),
                new RaritifiedPerk(ECPerks.PERCENT_PRISMA_DAMAGE, new RarityValues(Perk.VALUE, 2, 4, 6, 8, 10))//,
                //new RaritifiedPerk(ECPerks.INCREASE_TIME_ON_ENTERING_LEVEL, new RarityValues(Perk.VALUE,500, 800, 1100, 1400, 1700))
        );

        allRarities(context, ECItems.TIMELOST_CHESTPLATE.get(), List.of(new DepthReachedForgeUnlock(10), new DamageDealtForgeUnlock(ECDamageTypes.PRISMA, 1000)),
                List.of(
                        new RaritifiedCost(ECItems.PRISMA_SHARD.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 4, 32, 144, 576))
                ),

                new RaritifiedPerk(ECPerks.FLAT_REDUCE_DAMAGE_TAKEN, new RarityValues(Perk.VALUE, 0.2f, 0.4f, 0.6f, 0.8f, 1f)),
                new RaritifiedPerk(ECPerks.PERCENT_PRISMA_DAMAGE, new RarityValues(Perk.VALUE, 2, 4, 6, 8, 10))//,
                //new RaritifiedPerk(ECPerks.INCREASE_TIME_ON_ENTERING_LEVEL, new RarityValues(Perk.VALUE,500, 800, 1100, 1400, 1700))
        );

        allRarities(context, ECItems.TIMELOST_LEGGINGS.get(), List.of(new DepthReachedForgeUnlock(10), new DamageDealtForgeUnlock(ECDamageTypes.PRISMA, 1000)),
                List.of(
                        new RaritifiedCost(ECItems.PRISMA_SHARD.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 4, 32, 144, 576))
                ),

                new RaritifiedPerk(ECPerks.FLAT_REDUCE_DAMAGE_TAKEN, new RarityValues(Perk.VALUE, 0.2f, 0.4f, 0.6f, 0.8f, 1f)),
                new RaritifiedPerk(ECPerks.PERCENT_PRISMA_DAMAGE, new RarityValues(Perk.VALUE, 2, 4, 6, 8, 10))//,
                //new RaritifiedPerk(ECPerks.INCREASE_TIME_ON_ENTERING_LEVEL, new RarityValues(Perk.VALUE,500, 800, 1100, 1400, 1700))
        );

        allRarities(context, ECItems.TIMELOST_BOOTS.get(), List.of(new DepthReachedForgeUnlock(10), new DamageDealtForgeUnlock(ECDamageTypes.PRISMA, 1000)),
                List.of(
                        new RaritifiedCost(ECItems.PRISMA_SHARD.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 4, 32, 144, 576))
                ),

                new RaritifiedPerk(ECPerks.FLAT_REDUCE_DAMAGE_TAKEN, new RarityValues(Perk.VALUE, 0.2f, 0.4f, 0.6f, 0.8f, 1f)),
                new RaritifiedPerk(ECPerks.PERCENT_PRISMA_DAMAGE, new RarityValues(Perk.VALUE, 2, 4, 6, 8, 10))//,
                //new RaritifiedPerk(ECPerks.INCREASE_TIME_ON_ENTERING_LEVEL, new RarityValues(Perk.VALUE,500, 800, 1100, 1400, 1700))
        );

        allRarities(context, ECItems.FORSAKEN_HELMET.get(), List.of(new DepthReachedForgeUnlock(10), new DamageDealtForgeUnlock(ECDamageTypes.SOUL, 1000)),
                List.of(
                        new RaritifiedCost(ECItems.PRISMA_SHARD.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 4, 32, 144, 576))
                ),

                new RaritifiedPerk(ECPerks.FLAT_INCREASE_DAMAGE_TAKEN, new RarityValues(Perk.VALUE, 0.2f, 0.2f, 0.2f, 0.2f, 0.2f)),
                new RaritifiedPerk(ECPerks.EXTRA_PERCENTAGE_SOULS, new RarityValues(Perk.VALUE, 1.2f, 1.4f, 1.6f, 1.8f, 2)),
                new RaritifiedPerk(ECPerks.PERCENT_SOUL_DAMAGE, new RarityValues(Perk.VALUE, 4, 8, 12, 16, 20))
        );

        allRarities(context, ECItems.FORSAKEN_CHESTPLATE.get(), List.of(new DepthReachedForgeUnlock(10), new DamageDealtForgeUnlock(ECDamageTypes.SOUL, 1000)),
                List.of(
                        new RaritifiedCost(ECItems.PRISMA_SHARD.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 4, 32, 144, 576))
                ),

                new RaritifiedPerk(ECPerks.FLAT_INCREASE_DAMAGE_TAKEN, new RarityValues(Perk.VALUE, 0.2f, 0.2f, 0.2f, 0.2f, 0.2f)),
                new RaritifiedPerk(ECPerks.PERCENT_SOUL_DAMAGE, new RarityValues(Perk.VALUE, 4, 8, 12, 16, 20))
        );

        allRarities(context, ECItems.FORSAKEN_LEGGINGS.get(), List.of(new DepthReachedForgeUnlock(10), new DamageDealtForgeUnlock(ECDamageTypes.SOUL, 1000)),
                List.of(
                        new RaritifiedCost(ECItems.PRISMA_SHARD.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 4, 32, 144, 576))
                ),

                new RaritifiedPerk(ECPerks.FLAT_INCREASE_DAMAGE_TAKEN, new RarityValues(Perk.VALUE, 0.2f, 0.2f, 0.2f, 0.2f, 0.2f)),
                new RaritifiedPerk(ECPerks.PERCENT_SOUL_DAMAGE, new RarityValues(Perk.VALUE, 4, 8, 12, 16, 20))
        );

        allRarities(context, ECItems.FORSAKEN_BOOTS.get(), List.of(new DepthReachedForgeUnlock(10), new DamageDealtForgeUnlock(ECDamageTypes.SOUL, 1000)),
                List.of(
                        new RaritifiedCost(ECItems.PRISMA_SHARD.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 4, 32, 144, 576))
                ),

                new RaritifiedPerk(ECPerks.FLAT_INCREASE_DAMAGE_TAKEN, new RarityValues(Perk.VALUE, 0.2f, 0.2f, 0.2f, 0.2f, 0.2f)),
                new RaritifiedPerk(ECPerks.PERCENT_SOUL_DAMAGE, new RarityValues(Perk.VALUE, 4, 8, 12, 16, 20))
        );

        //queen's set, more lacerate damage for less soul and sculk damage
        allRarities(context, ECItems.QUEENS_CIRCLET.get(), List.of(new DepthReachedForgeUnlock(10), new DamageDealtForgeUnlock(ECDamageTypes.LACERATE, 1500)),
                List.of(
                        new RaritifiedCost(ECItems.LATTICE.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 4, 32, 144, 576)),
                        new RaritifiedCost(ECItems.LUCENT_DIE.get(), new RarityValues(1, 1, 1, 1, 1))
                ),

                new RaritifiedPerk(ECPerks.PERCENT_LACERATE_DAMAGE, new RarityValues(Perk.VALUE, 8, 10, 12, 14, 16)),
                new RaritifiedPerk(ECPerks.PERCENT_SOUL_DAMAGE, new RarityValues(Perk.VALUE, -8, -10, -12, -14, -16)),
                new RaritifiedPerk(ECPerks.PERCENT_SCULK_DAMAGE, new RarityValues(Perk.VALUE, -8, -10, -12, -14, -16))
        );

        allRarities(context, ECItems.QUEENS_KIRTLE.get(), List.of(new DepthReachedForgeUnlock(10), new DamageDealtForgeUnlock(ECDamageTypes.LACERATE, 1500)),
                List.of(
                        new RaritifiedCost(ECItems.LATTICE.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 4, 32, 144, 576)),
                        new RaritifiedCost(ECItems.LUCENT_DIE.get(), new RarityValues(1, 1, 1, 1, 1))
                ),

                new RaritifiedPerk(ECPerks.PERCENT_LACERATE_DAMAGE, new RarityValues(Perk.VALUE, 8, 10, 12, 14, 16)),
                new RaritifiedPerk(ECPerks.PERCENT_SOUL_DAMAGE, new RarityValues(Perk.VALUE, -8, -10, -12, -14, -16)),
                new RaritifiedPerk(ECPerks.PERCENT_SCULK_DAMAGE, new RarityValues(Perk.VALUE, -8, -10, -12, -14, -16))
        );

        allRarities(context, ECItems.QUEENS_DRAPES.get(), List.of(new DepthReachedForgeUnlock(10), new DamageDealtForgeUnlock(ECDamageTypes.LACERATE, 1500)),
                List.of(
                        new RaritifiedCost(ECItems.LATTICE.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 4, 32, 144, 576)),
                        new RaritifiedCost(ECItems.LUCENT_DIE.get(), new RarityValues(1, 1, 1, 1, 1))
                ),

                new RaritifiedPerk(ECPerks.PERCENT_LACERATE_DAMAGE, new RarityValues(Perk.VALUE, 8, 10, 12, 14, 16)),
                new RaritifiedPerk(ECPerks.PERCENT_SOUL_DAMAGE, new RarityValues(Perk.VALUE, -8, -10, -12, -14, -16)),
                new RaritifiedPerk(ECPerks.PERCENT_SCULK_DAMAGE, new RarityValues(Perk.VALUE, -8, -10, -12, -14, -16))
        );

        allRarities(context, ECItems.QUEENS_HEELS.get(), List.of(new DepthReachedForgeUnlock(10), new DamageDealtForgeUnlock(ECDamageTypes.LACERATE, 1500)),
                List.of(
                        new RaritifiedCost(ECItems.LATTICE.get(), new RarityValues(4, 32, 144, 576, 2304)),
                        new RaritifiedCost(ECItems.CRYSTAL_CORE.get(), new RarityValues(1, 4, 32, 144, 576)),
                        new RaritifiedCost(ECItems.LUCENT_DIE.get(), new RarityValues(1, 1, 1, 1, 1))
                ),

                new RaritifiedPerk(ECPerks.PERCENT_LACERATE_DAMAGE, new RarityValues(Perk.VALUE, 8, 10, 12, 14, 16)),
                new RaritifiedPerk(ECPerks.PERCENT_SOUL_DAMAGE, new RarityValues(Perk.VALUE, -8, -10, -12, -14, -16)),
                new RaritifiedPerk(ECPerks.PERCENT_SCULK_DAMAGE, new RarityValues(Perk.VALUE, -8, -10, -12, -14, -16))
        );
    }

    public static void register(BootstrapContext<BlacksmithEntry> context, BlacksmithEntry entry)
    {
        context.register(getKey(entry), entry);
    }

    public static ResourceKey<BlacksmithEntry> getKey(BlacksmithEntry entry)
    {
        return ResourceKey.create(Echoes.BLACKSMITH_ENTRY_KEY, Utils.rl("echoes", entry.getBase().item().identifier().getPath()));
    }

    //list must have 5 entries
    private record RaritifiedCost(Item item, RarityValues rarityValues)
    {
        public MaybeStack makeMaybeStack(Rarity rarity)
        {
            return new MaybeStack(item, (int) rarityValues.getForRarity(rarity));
        }

        //a quarter of the rarity's cost, rounded up
        public MaybeStack makeTapCost(Rarity rarity)
        {
            return new MaybeStack(item, (int) Math.ceil(rarityValues.getForRarity(rarity) / 4));
        }
    }

    private record RaritifiedPerk(Holder<Perk> perk, RarityValues... rarityValues)
    {
        public PerkInstance makePerkInstance(Rarity rarity)
        {
            Map<String, Float> valuesForRarity = new HashMap<>();

            for (RarityValues value : rarityValues)
            {
                if (value.id.isEmpty())
                    throw new IllegalStateException("tried to make perk instance with empty id: " + perk.value());
                valuesForRarity.put(value.id, value.getForRarity(rarity));
            }


            return new PerkInstance(perk.value(), valuesForRarity);
        }
    }

    private record RarityValues(String id, float common, float uncommon, float rare, float epic, float legendary)
    {
        public RarityValues(float common, float uncommon, float rare, float epic, float legendary)
        {
            this("", common, uncommon, rare, epic, legendary);
        }

        public RarityValues of(String id, float common, float uncommon, float rare, float epic, float legendary)
        {
            return new RarityValues(id, common, uncommon, rare, epic, legendary);
        }

        float getForRarity(Rarity rarity)
        {
            return switch (rarity)
            {
                case COMMON -> common;
                case UNCOMMON -> uncommon;
                case RARE -> rare;
                case EPIC -> epic;
                case LEGENDARY -> legendary;
                default -> common;
            };
        }
    }

    static void allRarities(BootstrapContext<BlacksmithEntry> context, Item item, List<ForgeUnlock> unlocks, List<RaritifiedCost> cost, RaritifiedPerk... perks)
    {
        List<BlacksmithEntry.Tier> tiers = new ArrayList<>();
        //for each rarity
        for (Rarity rarity : Rarity.values())
        {
            //all rarities does not include unique
            if (rarity.equals(Rarity.UNIQUE))
                break;

            //get all perks to add to item based on rarity
            List<PerkInstance> perksToAdd = Arrays.stream(perks).map(o -> o.makePerkInstance(rarity)).toList();

            //build DataComponentPatch
            DataComponentPatch patch = DataComponentPatch.builder()
                    .set(ECDataComponents.PERKS.get(), perksToAdd)
                    .set(ECDataComponents.RARITY.get(), rarity)
                    .build();

            //common is forged, every other rarity is tempered into
            List<MaybeStack> tapCost = rarity == Rarity.COMMON ? List.of() : cost.stream().map(o -> o.makeTapCost(rarity)).filter(o -> o.count() > 0).toList();
            int scoreNeeded = rarity == Rarity.COMMON ? 0 : 100;

            tiers.add(new BlacksmithEntry.Tier(rarity, new MaybeStack(BuiltInRegistries.ITEM.getKey(item), 1, patch), tapCost, scoreNeeded));
        }

        List<MaybeStack> forgeCost = cost.stream().map(o -> o.makeMaybeStack(Rarity.COMMON)).filter(o -> o.count() > 0).toList();

        register(context, new BlacksmithEntry(forgeCost, tiers, unlocks));
    }

    @Override
    public String getName()
    {
        return "BlacksmithEntries";
    }
}
