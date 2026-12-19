package com.wdiscute.echoes.registry;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.Rarity;
import com.wdiscute.echoes.item.buildingstick.BuildingStickSettings;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.utils.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;

public interface ECDataComponents
{
    DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Echoes.MOD_ID);

    DeferredHolder<DataComponentType<?>, DataComponentType<List<PerkInstance>>> PERKS = register(
            "perks", builder -> builder.persistent(PerkInstance.CODEC.listOf()));

    DeferredHolder<DataComponentType<?>, DataComponentType<Utils.Duo<Rarity, ResourceLocation>>> BLACKSMITH_ENTRY = register(
            "blacksmith_entry", builder -> builder.persistent(Utils.Duo.codec(Rarity.CODEC, ResourceLocation.CODEC)));

    //temper score towards the next rarity
    DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TEMPER_SCORE = register(
            "temper_score", builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    //blacksmith entry the blueprint unlocks
    DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> BLUEPRINT = register(
            "blueprint", builder -> builder.persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC));

    DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> RAMATTRA_CAN_USE = register(
            "ramattra_can_use", builder -> builder.persistent(Codec.BOOL));

    DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>> LINKED_BLOCK = register(
            "linked_block", builder -> builder.persistent(BlockPos.CODEC));

    DeferredHolder<DataComponentType<?>, DataComponentType<Rarity>> RARITY = register(
            "rarity", builder -> builder.persistent(Rarity.CODEC));

    DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> TIMELESS = register(
            "timeless", builder -> builder.persistent(UUIDUtil.CODEC));

    DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> IS_PRISMA_BLADE = register(
            "is_prisma_blade", builder -> builder.persistent(Codec.BOOL));

    //queen's requiem charges, and the game time the charge currently refilling started at
    DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGES = register(
            "charges", builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    DeferredHolder<DataComponentType<?>, DataComponentType<Long>> RECHARGE_START = register(
            "recharge_start", builder -> builder.persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));

    //souls gathered into rotdraw's bolt
    DeferredHolder<DataComponentType<?>, DataComponentType<Float>> BOLT_SOULS = register(
            "bolt_souls", builder -> builder.persistent(Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT));

    DeferredHolder<DataComponentType<?>, DataComponentType<BuildingStickSettings>> BUILDING_STICK = register(
            "building_stick", builder -> builder.persistent(BuildingStickSettings.CODEC));

    private static <T> DeferredHolder<DataComponentType<?>, DataComponentType<T>> register(String name,
                                                                                           UnaryOperator<DataComponentType.Builder<T>> builderOperator)
    {
        return DATA_COMPONENT_TYPES.register(name, () -> builderOperator.apply(DataComponentType.builder()).build());
    }

    static void register(IEventBus eventBus)
    {
        DATA_COMPONENT_TYPES.register(eventBus);
    }

}
