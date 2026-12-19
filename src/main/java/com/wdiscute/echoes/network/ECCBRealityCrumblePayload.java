package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.EchoesClient;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ECCBRealityCrumblePayload() implements CustomPacketPayload
{
    public static final Type<ECCBRealityCrumblePayload> TYPE = new Type<>(Echoes.rl("reality_crumble"));

    public static final StreamCodec<ByteBuf, ECCBRealityCrumblePayload> STREAM_CODEC = StreamCodec.unit(new ECCBRealityCrumblePayload());

    @Override
    public Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }

    public void handle(IPayloadContext context)
    {
        context.enqueueWork(EchoesClient::realityCrumble);
    }
}
