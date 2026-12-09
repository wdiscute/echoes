package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.entity.misc.specter.SpecterEmote;
import com.wdiscute.echoes.entity.misc.specter.SpecterEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ECCBSpecterEmotePayload(SpecterEmote emote, int entityId) implements CustomPacketPayload
{
    public static final Type<ECCBSpecterEmotePayload> TYPE = new Type<>(Echoes.rl("emote"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ECCBSpecterEmotePayload> STREAM_CODEC = StreamCodec.composite(
            SpecterEmote.STREAM_CODEC,
            ECCBSpecterEmotePayload::emote,
            ByteBufCodecs.VAR_INT,
            ECCBSpecterEmotePayload::entityId,
            ECCBSpecterEmotePayload::new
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
            if (context.player().level().getEntity(entityId) instanceof SpecterEntity specter)
                specter.playEmote(emote);
        });
    }
}
