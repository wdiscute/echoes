package com.wdiscute.echoes.registry;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.blocks.prismastorage.PrismaStorageContainer;
import com.wdiscute.echoes.builder.BuilderReturn;
import com.wdiscute.echoes.builder.PlaytestReturn;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.damage.Fester;
import com.wdiscute.echoes.timeless.TimelessData;
import com.wdiscute.echoes.timeless.TimelessHearts;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.timeless.TimelessInventory;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import net.minecraft.Util;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public interface ECDataAttachments
{
    DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(
            NeoForgeRegistries.ATTACHMENT_TYPES, Echoes.MOD_ID);

    Supplier<AttachmentType<TimelessData>> TIMELESS_DATA = ATTACHMENT_TYPES.register(
            "timeless_data", () -> AttachmentType.builder(() -> TimelessData.EMPTY)
                    .sync(TimelessData.STREAM_CODEC)
                    .serialize(TimelessData.CODEC)
                    .copyOnDeath()
                    .build()
    );

    Supplier<AttachmentType<TimelessInventory>> TIMELESS_INVENTORY = ATTACHMENT_TYPES.register(
            "timeless_inventory", () -> AttachmentType.builder(() -> new TimelessInventory(Map.of()))
                    .sync(TimelessInventory.STREAM_CODEC)
                    .serialize(TimelessInventory.CODEC)
                    .copyOnDeath()
                    .build()
    );

    Supplier<AttachmentType<TimelessHearts>> TIMELESS_HEARTS = ATTACHMENT_TYPES.register(
            "timeless_hearts", () -> AttachmentType.builder(() -> TimelessHearts.EMPTY)
                    .sync(TimelessHearts.STREAM_CODEC)
                    .serialize(TimelessHearts.CODEC)
                    .copyOnDeath()
                    .build()
    );

    Supplier<AttachmentType<Float>> SOULS = ATTACHMENT_TYPES.register(
            "souls", () -> AttachmentType.builder(() -> 0f)
                    .sync(ByteBufCodecs.FLOAT)
                    .serialize(Codec.FLOAT)
                    .copyOnDeath()
                    .build()
    );

    Supplier<AttachmentType<Float>> MAX_SOULS = ATTACHMENT_TYPES.register(
            "max_souls", () -> AttachmentType.builder(() -> 100f)
                    .sync(ByteBufCodecs.FLOAT)
                    .serialize(Codec.FLOAT)
                    .copyOnDeath()
                    .build()
    );

    //ticks left for each soul flying to the player, rewarded when it reaches 0
    Supplier<AttachmentType<List<Integer>>> PENDING_SOULS = ATTACHMENT_TYPES.register(
            "pending_souls", () -> AttachmentType.<List<Integer>>builder(() -> new ArrayList<>())
                    .build()
    );

    //ticks left before the last player alive dies while reality crumbles
    Supplier<AttachmentType<Integer>> CRUMBLING = ATTACHMENT_TYPES.register(
            "crumbling", () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT)
                    .build()
    );

    //lacerate stacks on an entity, synced so clients can show them
    Supplier<AttachmentType<Integer>> LACERATE = ATTACHMENT_TYPES.register(
            "lacerate", () -> AttachmentType.builder(() -> 0)
                    .sync(ByteBufCodecs.VAR_INT)
                    .serialize(Codec.INT)
                    .build()
    );

    //fester on an entity, synced so clients can show it
    Supplier<AttachmentType<Fester>> FESTER = ATTACHMENT_TYPES.register(
            "fester", () -> AttachmentType.builder(() -> new Fester(0, 0, Util.NIL_UUID, ItemStack.EMPTY))
                    .sync(Fester.STREAM_CODEC)
                    .serialize(Fester.CODEC)
                    .build()
    );

    //used for checking if an entity can pick up a lantern of if it already has one
    Supplier<AttachmentType<Boolean>> HAS_LANTERN = ATTACHMENT_TYPES.register(
            "has_lantern", () -> AttachmentType.builder(() -> false)
                    .build()
    );

    Supplier<AttachmentType<Float>> LOOT_COUNT = ATTACHMENT_TYPES.register(
            "loot_count", () -> AttachmentType.builder(() -> 0f)
                    .serialize(Codec.FLOAT)
                    .build()
    );

    Supplier<AttachmentType<List<PerkInstance>>> PERKS = ATTACHMENT_TYPES.register(
            "perks", () -> AttachmentType.builder(() -> List.<PerkInstance>of())
                    .serialize(PerkInstance.CODEC.listOf())
                    .sync(PerkInstance.STREAM_CODEC.apply(ByteBufCodecs.list()))
                    .build()
    );

    //per player prisma storage inventory
    Supplier<AttachmentType<List<MaybeStack>>> PRISMA_STORAGE = ATTACHMENT_TYPES.register(
            "prisma_storage", () -> AttachmentType.builder(() -> Collections.nCopies(PrismaStorageContainer.SIZE, MaybeStack.EMPTY))
                    .serialize(MaybeStack.CODEC.listOf())
                    .copyOnDeath()
                    .build()
    );

    //blacksmith entries the player learned from blueprints
    Supplier<AttachmentType<List<ResourceLocation>>> UNLOCKED_BLUEPRINTS = ATTACHMENT_TYPES.register(
            "unlocked_blueprints", () -> AttachmentType.builder(() -> List.<ResourceLocation>of())
                    .serialize(ResourceLocation.CODEC.listOf())
                    .sync(ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()))
                    .copyOnDeath()
                    .build()
    );

    //ids of the wisps the player freed
    Supplier<AttachmentType<List<ResourceLocation>>> WISPS = ATTACHMENT_TYPES.register(
            "wisps", () -> AttachmentType.builder(() -> List.<ResourceLocation>of())
                    .serialize(ResourceLocation.CODEC.listOf())
                    .sync(ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()))
                    .copyOnDeath()
                    .build()
    );

    //total echo damage the player dealt of each type
    Supplier<AttachmentType<Map<ResourceKey<EchoDamageType>, Float>>> DAMAGE_DEALT = ATTACHMENT_TYPES.register(
            "damage_dealt", () -> AttachmentType.builder(() -> Map.<ResourceKey<EchoDamageType>, Float>of())
                    .serialize(Codec.unboundedMap(ResourceKey.codec(Echoes.DAMAGE_TYPE_KEY), Codec.FLOAT))
                    .copyOnDeath()
                    .build()
    );

    //where the player was and what they carried before entering the level builder
    Supplier<AttachmentType<BuilderReturn>> BUILDER_RETURN = ATTACHMENT_TYPES.register(
            "builder_return", () -> AttachmentType.builder(() -> BuilderReturn.EMPTY)
                    .serialize(BuilderReturn.CODEC)
                    .copyOnDeath()
                    .build()
    );

    //everything a playtest changes on the player, put back once it ends
    Supplier<AttachmentType<PlaytestReturn>> PLAYTEST_RETURN = ATTACHMENT_TYPES.register(
            "playtest_return", () -> AttachmentType.builder(() -> PlaytestReturn.EMPTY)
                    .serialize(PlaytestReturn.CODEC)
                    .copyOnDeath()
                    .build()
    );

    static void register(IEventBus eventBus)
    {
        ATTACHMENT_TYPES.register(eventBus);
    }
}
