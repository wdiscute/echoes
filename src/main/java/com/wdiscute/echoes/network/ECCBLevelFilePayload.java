package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.builder.client.BuilderClient;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ECCBLevelFilePayload(String name, byte[] bytes) implements CustomPacketPayload
{
    public static final Type<ECCBLevelFilePayload> TYPE = new Type<>(Echoes.rl("level_file_export"));

    public static final StreamCodec<ByteBuf, ECCBLevelFilePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            ECCBLevelFilePayload::name,
            ByteBufCodecs.BYTE_ARRAY,
            ECCBLevelFilePayload::bytes,
            ECCBLevelFilePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }

    public void handle(IPayloadContext context)
    {
        context.enqueueWork(() -> BuilderClient.saveFile(this));
    }
}
