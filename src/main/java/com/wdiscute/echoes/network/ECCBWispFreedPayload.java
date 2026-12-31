package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.EchoesClient;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ECCBWispFreedPayload(BlockPos pos, int player) implements CustomPacketPayload
{
    public static final Type<ECCBWispFreedPayload> TYPE = new Type<>(Echoes.rl("wisp_freed"));

    public static final StreamCodec<FriendlyByteBuf, ECCBWispFreedPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            ECCBWispFreedPayload::pos,
            ByteBufCodecs.VAR_INT,
            ECCBWispFreedPayload::player,
            ECCBWispFreedPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }

    public void handle(IPayloadContext context)
    {
        context.enqueueWork(() -> EchoesClient.wispFreed(this));
    }
}
