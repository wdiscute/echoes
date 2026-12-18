package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.EchoesClient;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ECCBTemperStrikePayload(int percent, boolean doubled, boolean rankedUp) implements CustomPacketPayload
{
    public static final Type<ECCBTemperStrikePayload> TYPE = new Type<>(Echoes.rl("temper_strike"));

    public static final StreamCodec<ByteBuf, ECCBTemperStrikePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            ECCBTemperStrikePayload::percent,
            ByteBufCodecs.BOOL,
            ECCBTemperStrikePayload::doubled,
            ByteBufCodecs.BOOL,
            ECCBTemperStrikePayload::rankedUp,
            ECCBTemperStrikePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }

    public void handle(IPayloadContext context)
    {
        context.enqueueWork(() -> EchoesClient.temperStrike(this));
    }
}
