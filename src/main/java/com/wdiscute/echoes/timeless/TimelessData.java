package com.wdiscute.echoes.timeless;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.utils.Counter;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public record TimelessData(long timeToExit,
                           int currentStage,
                           int maxStage,
                           Counter<ResourceLocation> levelsCompleted
)
{
    public static final TimelessData EMPTY = new TimelessData(Long.MAX_VALUE, -1, -1, new Counter<>());

    public static final Codec<TimelessData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.LONG.fieldOf("time_to_exit").forGetter(t -> t.timeToExit),
                    Codec.INT.fieldOf("current_stage").forGetter(t -> t.currentStage),
                    Codec.INT.fieldOf("max_stage").forGetter(t -> t.maxStage),
                    Counter.codec(ResourceLocation.CODEC).fieldOf("levels_played").forGetter(o -> o.levelsCompleted)
            ).apply(instance, TimelessData::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, TimelessData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, data -> data.timeToExit,
            ByteBufCodecs.INT, data -> data.currentStage,
            ByteBufCodecs.INT, data -> data.maxStage,
            Counter.streamCodec(ResourceLocation.STREAM_CODEC), data -> data.levelsCompleted,
            TimelessData::new
    );

    public static TimelessData get(Player player)
    {
        return player.getData(ECDataAttachments.TIMELESS_DATA);
    }

    private TimelessData withTimeToExit(long timeToExit)
    {
        return new TimelessData(timeToExit, currentStage, maxStage, levelsCompleted);
    }

    private TimelessData withCurrentStage(int currentStage)
    {
        return new TimelessData(timeToExit, currentStage, maxStage, levelsCompleted);
    }

    private TimelessData withMaxStage(int maxStage)
    {
        return new TimelessData(timeToExit, currentStage, maxStage, levelsCompleted);
    }

    private TimelessData withStageCount(Counter<ResourceLocation> stageCount)
    {
        return new TimelessData(timeToExit, currentStage, maxStage, stageCount);
    }

    //setters helpers
    //time to exit
    public static void setTimeToExit(Player player, long timeToExit)
    {
        TimelessData data = player.getData(ECDataAttachments.TIMELESS_DATA);
        player.setData(ECDataAttachments.TIMELESS_DATA, data.withTimeToExit(timeToExit));
    }

    //currentStage
    public static void setCurrentStage(Player player, int currentStage)
    {
        TimelessData data = player.getData(ECDataAttachments.TIMELESS_DATA);
        player.setData(ECDataAttachments.TIMELESS_DATA, data.withCurrentStage(currentStage));
    }

    //max stage
    public static void setMaxStage(Player player, int currentStage)
    {
        //do not set if tutorial level
        if (currentStage == -1) return;

        //set to 1 if died on hub (lol)
        if (currentStage == 0)
            currentStage = 1;

        TimelessData data = player.getData(ECDataAttachments.TIMELESS_DATA);
        if (currentStage > data.maxStage())
            player.setData(ECDataAttachments.TIMELESS_DATA, data.withMaxStage(currentStage));
    }

    public static void resetProgress(ServerPlayer player)
    {
        TimelessData data = player.getData(ECDataAttachments.TIMELESS_DATA);
        player.setData(ECDataAttachments.TIMELESS_DATA, data.withMaxStage(-1).withStageCount(new Counter<>()));
    }

    public static void increaseStageCount(Player player, ResourceLocation stage)
    {
        TimelessData data = player.getData(ECDataAttachments.TIMELESS_DATA);
        player.setData(ECDataAttachments.TIMELESS_DATA, data.withStageCount(new Counter<>(data.levelsCompleted.toMap()).add(stage)));
    }
}
