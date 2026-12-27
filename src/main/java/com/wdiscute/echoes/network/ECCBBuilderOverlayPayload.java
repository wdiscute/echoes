package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.builder.client.BuilderOverlayLayer;
import com.wdiscute.echoes.timeless.type.TimelessType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ECCBBuilderOverlayPayload(String name, TimelessType objective, int enemies, int chests) implements CustomPacketPayload
{
    public static final Type<ECCBBuilderOverlayPayload> TYPE = new Type<>(Echoes.rl("builder_overlay"));

    public static final StreamCodec<FriendlyByteBuf, ECCBBuilderOverlayPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            ECCBBuilderOverlayPayload::name,
            TimelessType.STREAM_CODEC,
            ECCBBuilderOverlayPayload::objective,
            ByteBufCodecs.VAR_INT,
            ECCBBuilderOverlayPayload::enemies,
            ByteBufCodecs.VAR_INT,
            ECCBBuilderOverlayPayload::chests,
            ECCBBuilderOverlayPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }

    public void handle(IPayloadContext context)
    {
        context.enqueueWork(() -> BuilderOverlayLayer.info = this);
    }
}
