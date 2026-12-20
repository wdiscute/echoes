package com.wdiscute.echoes;

import net.neoforged.neoforge.common.ModConfigSpec;

public class ECConfig
{
    private static final ModConfigSpec.Builder BUILDER_CLIENT = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLE_PORTAL_POST_PROCESSING = BUILDER_CLIENT
            .comment("How portals look")
            .translation("echoes.configuration.rendering")
            .push("rendering")
            .comment("Whether portals should apply the post-processing effects.")
            .translation("echoes.configuration.enable_portal_post_processing")
            .define("enable_portal_post_processing", false);

    static final ModConfigSpec SPEC = BUILDER_CLIENT.pop().build();


    private static final ModConfigSpec.Builder BUILDER_SERVER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue GLOBAL_EXTRA_TIMELESS_LOOT_DROPS = BUILDER_SERVER
            .comment("Loot found inside the Timeless")
            .translation("echoes.configuration.loot")
            .push("loot")
            .comment("Each level will multiply the loot drops by this amount")
            .translation("echoes.configuration.global_extra_timeless_duration")
            .defineInRange("global_extra_timeless_loot_drops", 0.1d, 0, Float.MAX_VALUE);

    public static final ModConfigSpec.IntValue BASE_CHEST_ROLLS = BUILDER_SERVER
            .comment("How many base rolls to do per chest")
            .translation("echoes.configuration.base_chest_rolls")
            .defineInRange("base_chest_rolls", 5, 0, Integer.MAX_VALUE);

    public static final ModConfigSpec.BooleanValue INVENTORY_SWAP = BUILDER_SERVER
            .pop()
            .comment("What players can do inside the Timeless")
            .translation("echoes.configuration.timeless")
            .push("timeless")
            .comment("If true, players swap to a separate inventory inside the Timeless. If false, they keep the same inventory inside and outside.")
            .translation("echoes.configuration.inventory_swap")
            .define("inventory_swap", true);

    public static final ModConfigSpec.BooleanValue ALLOW_BLOCK_PLACING = BUILDER_SERVER
            .comment("If true, players can place blocks inside the Timeless.")
            .translation("echoes.configuration.allow_block_placing")
            .define("allow_block_placing", false);

    public static final ModConfigSpec.BooleanValue ALLOW_BLOCK_BREAKING = BUILDER_SERVER
            .comment("If true, players can break any block inside the Timeless. If false, only blocks tagged echoes:breakable_in_timeless can be broken.")
            .translation("echoes.configuration.allow_block_breaking")
            .define("allow_block_breaking", false);

    public static final ModConfigSpec.BooleanValue ALLOW_CRAFTING = BUILDER_SERVER
            .comment("If true, players can craft items inside the Timeless.")
            .translation("echoes.configuration.allow_crafting")
            .define("allow_crafting", false);

    public static final ModConfigSpec.BooleanValue NATURAL_REGENERATION = BUILDER_SERVER
            .comment("If true, players slowly regenerate health inside the Timeless like they would with a full hunger bar.")
            .translation("echoes.configuration.natural_regeneration")
            .define("natural_regeneration", false);

    public static final ModConfigSpec.DoubleValue TEMPER_DOUBLE_CHANCE = BUILDER_SERVER
            .pop()
            .comment("Tempering at the Gleemslate Anvil")
            .translation("echoes.configuration.gleemslate_anvil")
            .push("gleemslate_anvil")
            .comment("Chance for a strike at the Gleemslate Anvil to give double temper progress.")
            .translation("echoes.configuration.temper_double_chance")
            .defineInRange("temper_double_chance", 0.1d, 0d, 1d);

    public static final ModConfigSpec.BooleanValue SHOW_FORGE_UNLOCKS = BUILDER_SERVER
            .comment("If true, locked entries at the Gleemslate Anvil show how to unlock them.")
            .translation("echoes.configuration.show_forge_unlocks")
            .define("show_forge_unlocks", true);

    public static final ModConfigSpec.IntValue PORTAL_REGEN_TIME = BUILDER_SERVER
            .pop()
            .comment("Timeless portals")
            .translation("echoes.configuration.portal")
            .push("portal")
            .comment("Seconds a closed portal takes to reopen. Feeding it an echo shard halves the time left.")
            .translation("echoes.configuration.portal_regen_time")
            .defineInRange("portal_regen_time", 900, 1, Integer.MAX_VALUE);

    static final ModConfigSpec SPEC_SERVER = BUILDER_SERVER.pop().build();
}
