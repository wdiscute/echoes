package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.entity.misc.specter.SpecterEmote;
import com.wdiscute.echoes.entity.misc.specter.SpecterEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ECSBSpecterAttemptEmotePayload(SpecterEmote emote) implements CustomPacketPayload
{
    public static final Type<ECSBSpecterAttemptEmotePayload> TYPE = new Type<>(Echoes.rl("emote_attempt"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ECSBSpecterAttemptEmotePayload> STREAM_CODEC = StreamCodec.composite(
            SpecterEmote.STREAM_CODEC,
            ECSBSpecterAttemptEmotePayload::emote,
            ECSBSpecterAttemptEmotePayload::new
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
            if (!(context.player() instanceof ServerPlayer sp))
                return;

            //specter sits on its player
            for (SpecterEntity specter : sp.level().getEntitiesOfClass(SpecterEntity.class, sp.getBoundingBox().inflate(2)))
            {
                if (specter.player == sp)
                    PacketDistributor.sendToPlayersTrackingEntity(specter, new ECCBSpecterEmotePayload(emote, specter.getId()));
            }
        });
    }
}
