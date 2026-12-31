package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.wisps.WispLanternBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ECSBWispFreePayload(BlockPos pos) implements CustomPacketPayload
{
    public static final Type<ECSBWispFreePayload> TYPE = new Type<>(Echoes.rl("wisp_free"));

    public static final StreamCodec<FriendlyByteBuf, ECSBWispFreePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            ECSBWispFreePayload::pos,
            ECSBWispFreePayload::new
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
            if (!(context.player() instanceof ServerPlayer sp)) return;
            if (sp.isSpectator()) return;
            if (!sp.level().dimension().equals(Echoes.TIMELESS)) return;
            if (!sp.canInteractWithBlock(pos, 1)) return;

            if (sp.level().getBlockEntity(pos) instanceof WispLanternBlockEntity be)
                be.free(sp);
        });
    }
}
