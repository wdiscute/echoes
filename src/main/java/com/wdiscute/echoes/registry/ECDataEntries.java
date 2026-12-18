package com.wdiscute.echoes.registry;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.timeless.TimelessLevelEntry;
import com.wdiscute.echoes.timeless.TimelessEnemyEntry;
import com.wdiscute.echoes.timeless.TimelessLootEntry;
import com.wdiscute.utils.DataEntry;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;

public interface ECDataEntries
{
    DataEntry.MultiEntry<TimelessLevelEntry> TIMELESS_LEVELS = DataEntry.MultiEntry.register(Echoes.rl("timeless_levels"),
            TimelessLevelEntry.CODEC);

    DataEntry.MultiEntry<TimelessLootEntry> TIMELESS_LOOT = DataEntry.MultiEntry.register(Echoes.rl("timeless_loot"),
            TimelessLootEntry.CODEC).sync(TimelessLootEntry.STREAM_CODEC);

    DataEntry.MultiEntry<TimelessLootEntry> CHEST_LOOT = DataEntry.MultiEntry.register(Echoes.rl("chest_loot"),
            TimelessLootEntry.CODEC).sync(TimelessLootEntry.STREAM_CODEC);

    DataEntry.MultiEntry<Utils.Duo<ResourceLocation, Float>> SOULS = DataEntry.MultiEntry.register(Echoes.rl("souls_per_entity"),
            Utils.Duo.codec(ResourceLocation.CODEC, "entity", Codec.FLOAT, "souls"));

    //perks every player has, before their own perks
    DataEntry.MultiEntry<PerkInstance> DEFAULT_PERKS = DataEntry.MultiEntry.register(Echoes.rl("default_perks"),
            PerkInstance.CODEC).sync(PerkInstance.STREAM_CODEC);

    DataEntry.MultiEntry<TimelessEnemyEntry> GROUND_MELEE_ENEMIES = DataEntry.MultiEntry.register(Echoes.rl("ground_melee_enemies"),
            TimelessEnemyEntry.CODEC);

    DataEntry.MultiEntry<TimelessEnemyEntry> GROUND_RANGED_ENEMIES = DataEntry.MultiEntry.register(Echoes.rl("ground_ranged_enemies"),
            TimelessEnemyEntry.CODEC);

    DataEntry.MultiEntry<TimelessEnemyEntry> FLYING_ENEMIES = DataEntry.MultiEntry.register(Echoes.rl("flying_enemies"),
            TimelessEnemyEntry.CODEC);

    //full texture paths including .png, synced so the client renderer can pick one
    DataEntry.MultiEntry<ResourceLocation> PORTAL_SHAPES = DataEntry.MultiEntry.register(Echoes.rl("portal_shapes"),
            ResourceLocation.CODEC).sync(ResourceLocation.STREAM_CODEC.cast());

    DataEntry<ResourceLocation> STARTER_ITEM = DataEntry.register(Echoes.rl("starter_item"),
            ResourceLocation.CODEC,
            Echoes.MISSINGNO);

    static void register(IEventBus bus){}
}
