package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.builder.BuilderSession;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record ECSBBuilderPairPayload(UUID level, Block block, Block sculk) implements CustomPacketPayload
{
    public static final Type<ECSBBuilderPairPayload> TYPE = new Type<>(Echoes.rl("builder_pair"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ECSBBuilderPairPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            ECSBBuilderPairPayload::level,
            ByteBufCodecs.registry(Registries.BLOCK),
            ECSBBuilderPairPayload::block,
            ByteBufCodecs.registry(Registries.BLOCK),
            ECSBBuilderPairPayload::sculk,
            ECSBBuilderPairPayload::new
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
                BuilderSession.setPair(sp, level, block, sculk);
        });
    }
}
