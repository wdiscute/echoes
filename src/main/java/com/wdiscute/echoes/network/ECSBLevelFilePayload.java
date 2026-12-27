package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.builder.BuilderSession;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ECSBLevelFilePayload(byte[] bytes) implements CustomPacketPayload
{
    //4 mb
    public static final int MAX_SIZE = 4 * 1024 * 1024;

    public static final Type<ECSBLevelFilePayload> TYPE = new Type<>(Echoes.rl("level_file_import"));

    public static final StreamCodec<ByteBuf, ECSBLevelFilePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.byteArray(MAX_SIZE),
            ECSBLevelFilePayload::bytes,
            ECSBLevelFilePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }

    public void handle(IPayloadContext context)
    {
        context.enqueueWork(() ->
        {
            if (context.player() instanceof ServerPlayer sp)
                BuilderSession.importLevel(sp, bytes);
        });
    }
}
