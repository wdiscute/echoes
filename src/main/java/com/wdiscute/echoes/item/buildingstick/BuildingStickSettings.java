package com.wdiscute.echoes.item.buildingstick;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.utils.StringRepresentableAutoForEnums;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

import java.util.List;

public record BuildingStickSettings(Mode mode, int size, Block block, List<Block> from, List<Block> to)
{
    public static final int ROWS = 10;
    public static final int MAX_SIZE = 16;

    public static final Codec<BuildingStickSettings> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Mode.CODEC.fieldOf("mode").forGetter(BuildingStickSettings::mode),
                    Codec.INT.fieldOf("size").forGetter(BuildingStickSettings::size),
                    BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(BuildingStickSettings::block),
                    BuiltInRegistries.BLOCK.byNameCodec().listOf().fieldOf("from").forGetter(BuildingStickSettings::from),
                    BuiltInRegistries.BLOCK.byNameCodec().listOf().fieldOf("to").forGetter(BuildingStickSettings::to)
            ).apply(instance, BuildingStickSettings::new)
    );

    public enum Mode implements StringRepresentableAutoForEnums
    {
        CUBE,
        SQUARE,
        CIRCLE,
        SPHERE,
        PILLAR,
        RANDOM_PILLAR,
        SWAP,
        ;

        public static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);
        public static final StreamCodec<FriendlyByteBuf, Mode> STREAM_CODEC = NeoForgeStreamCodecs.enumCodec(Mode.class);

        public Component getName()
        {
            return Component.translatable("echoes.building_stick.mode." + getSerializedName());
        }
    }
}
