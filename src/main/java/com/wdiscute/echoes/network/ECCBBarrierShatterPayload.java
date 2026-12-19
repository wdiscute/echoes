package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.EchoesClient;
import com.wdiscute.echoes.blocks.PrismaPaneBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

public record ECCBBarrierShatterPayload(List<Shard> shards) implements CustomPacketPayload
{
    public static final Type<ECCBBarrierShatterPayload> TYPE = new Type<>(Echoes.rl("barrier_shatter"));

    //a broken barrier block and the way it faced
    public record Shard(BlockPos pos, PrismaPaneBlock.Facing facing)
    {
        public static final StreamCodec<FriendlyByteBuf, Shard> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC,
                Shard::pos,
                NeoForgeStreamCodecs.enumCodec(PrismaPaneBlock.Facing.class),
                Shard::facing,
                Shard::new
        );
    }

    public static final StreamCodec<FriendlyByteBuf, ECCBBarrierShatterPayload> STREAM_CODEC = StreamCodec.composite(
            Shard.STREAM_CODEC.apply(ByteBufCodecs.list()),
            ECCBBarrierShatterPayload::shards,
            ECCBBarrierShatterPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }

    public void handle(IPayloadContext context)
    {
        context.enqueueWork(() -> EchoesClient.barrierShatter(this));
    }
}
