package com.wdiscute.echoes.datagen;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.echoes.registry.ECItems;
import com.wdiscute.echoes.registry.ECStats;
import com.wdiscute.echoes.registry.ECTriggers;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.PlayerPredicate;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.data.AdvancementProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Optional;
import java.util.function.Consumer;

public class DGECAdvancementProvider implements AdvancementProvider.AdvancementGenerator
{
    @Override
    public void generate(HolderLookup.Provider registries, Consumer<AdvancementHolder> saver, ExistingFileHelper existingFileHelper)
    {
        PlayerTrigger.TriggerInstance any = new PlayerTrigger.TriggerInstance(Optional.empty());

        //found portal
        AdvancementHolder foundPortal = Advancement.Builder.advancement()
                .display(ECBlocks.PORTAL.get(),
                        Component.translatable("advancements.echoes.found_portal.title"),
                        Component.translatable("advancements.echoes.found_portal.description"),
                        Echoes.rl("textures/block/sculked_deepslate.png"),
                        AdvancementType.TASK, true, true, false)
                .addCriterion("found_portal", ECTriggers.FOUND_PORTAL.get().createCriterion(any))
                .save(saver, "echoes:found_portal");

        //first timeless loot
        Advancement.Builder.advancement()
                .parent(foundPortal)
                .display(ECItems.TIME_KEEPER.get(),
                        Component.translatable("advancements.echoes.timeless_loot.title"),
                        Component.translatable("advancements.echoes.timeless_loot.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("picked_up_timeless_loot", ECTriggers.PICKED_UP_TIMELESS_LOOT.get().createCriterion(any))
                .save(saver, "echoes:timeless_loot");

        //first death in timeless
        AdvancementHolder timelessDeath = Advancement.Builder.advancement()
                .parent(foundPortal)
                .display(Items.TOTEM_OF_UNDYING,
                        Component.translatable("advancements.echoes.timeless_death.title"),
                        Component.translatable("advancements.echoes.timeless_death.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("died_in_timeless", ECTriggers.DIED_IN_TIMELESS.get().createCriterion(any))
                .save(saver, "echoes:timeless_death");

        //10 deaths in timeless
        AdvancementHolder timelessDeaths10 = Advancement.Builder.advancement()
                .parent(timelessDeath)
                .display(ECItems.RECOVERY_TOTEM_ITEM.get(),
                        Component.translatable("advancements.echoes.timeless_deaths_10.title"),
                        Component.translatable("advancements.echoes.timeless_deaths_10.description"),
                        null, AdvancementType.GOAL, true, true, false)
                .addCriterion("died_in_timeless", ECTriggers.DIED_IN_TIMELESS.get().createCriterion(statAtLeast(ECStats.TIMELESS_DEATHS, 10)))
                .save(saver, "echoes:timeless_deaths_10");

        //50 deaths in timeless
        Advancement.Builder.advancement()
                .parent(timelessDeaths10)
                .display(Items.SKELETON_SKULL,
                        Component.translatable("advancements.echoes.timeless_deaths_50.title"),
                        Component.translatable("advancements.echoes.timeless_deaths_50.description"),
                        null, AdvancementType.CHALLENGE, true, true, false)
                .addCriterion("died_in_timeless", ECTriggers.DIED_IN_TIMELESS.get().createCriterion(statAtLeast(ECStats.TIMELESS_DEATHS, 50)))
                .save(saver, "echoes:timeless_deaths_50");

        //1 hour in timeless
        AdvancementHolder timeless1h = Advancement.Builder.advancement()
                .parent(foundPortal)
                .display(Items.CLOCK,
                        Component.translatable("advancements.echoes.time_in_timeless_1h.title"),
                        Component.translatable("advancements.echoes.time_in_timeless_1h.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("time_in_timeless", ECTriggers.TIME_IN_TIMELESS.get().createCriterion(statAtLeast(ECStats.TIME_IN_TIMELESS, 72000)))
                .save(saver, "echoes:time_in_timeless_1h");

        //5 hours in timeless
        AdvancementHolder timeless5h = Advancement.Builder.advancement()
                .parent(timeless1h)
                .display(Items.CLOCK,
                        Component.translatable("advancements.echoes.time_in_timeless_5h.title"),
                        Component.translatable("advancements.echoes.time_in_timeless_5h.description"),
                        null, AdvancementType.GOAL, true, true, false)
                .addCriterion("time_in_timeless", ECTriggers.TIME_IN_TIMELESS.get().createCriterion(statAtLeast(ECStats.TIME_IN_TIMELESS, 360000)))
                .save(saver, "echoes:time_in_timeless_5h");

        //15 hours in timeless
        Advancement.Builder.advancement()
                .parent(timeless5h)
                .display(Items.CLOCK,
                        Component.translatable("advancements.echoes.time_in_timeless_15h.title"),
                        Component.translatable("advancements.echoes.time_in_timeless_15h.description"),
                        null, AdvancementType.CHALLENGE, true, true, false)
                .addCriterion("time_in_timeless", ECTriggers.TIME_IN_TIMELESS.get().createCriterion(statAtLeast(ECStats.TIME_IN_TIMELESS, 1080000)))
                .save(saver, "echoes:time_in_timeless_15h");

        //first display purchase
        AdvancementHolder boughtFromDisplay = Advancement.Builder.advancement()
                .parent(foundPortal)
                .display(ECBlocks.DISPLAY.get(),
                        Component.translatable("advancements.echoes.bought_from_display.title"),
                        Component.translatable("advancements.echoes.bought_from_display.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("bought_from_display", ECTriggers.BOUGHT_FROM_DISPLAY.get().createCriterion(any))
                .save(saver, "echoes:bought_from_display");

        //first upgrade
        Advancement.Builder.advancement()
                .parent(boughtFromDisplay)
                .display(ECBlocks.UPGRADER.get(),
                        Component.translatable("advancements.echoes.upgraded_item.title"),
                        Component.translatable("advancements.echoes.upgraded_item.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("upgraded_item", ECTriggers.UPGRADED_ITEM.get().createCriterion(any))
                .save(saver, "echoes:upgraded_item");
    }

    //player has at least min of a custom stat
    private static PlayerTrigger.TriggerInstance statAtLeast(DeferredHolder<ResourceLocation, ResourceLocation> stat, int min)
    {
        PlayerPredicate predicate = PlayerPredicate.Builder.player()
                .addStat(Stats.CUSTOM, BuiltInRegistries.CUSTOM_STAT.getHolderOrThrow(stat.getKey()), MinMaxBounds.Ints.atLeast(min))
                .build();

        return new PlayerTrigger.TriggerInstance(Optional.of(EntityPredicate.wrap(EntityPredicate.Builder.entity().subPredicate(predicate))));
    }
}
