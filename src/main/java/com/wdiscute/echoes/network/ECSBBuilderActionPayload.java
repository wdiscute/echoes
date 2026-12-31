package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.builder.BuilderSession;
import net.minecraft.Util;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record ECSBBuilderActionPayload(Action action, UUID level, String name, String template, long value) implements CustomPacketPayload
{
    public enum Action
    {
        OPEN,
        MY_LEVELS,
        CREATE,
        ENTER,
        SETTINGS,
        IMPORT_TEMPLATE,
        PLAYTEST_TEMPLATE,
        COPY,
        DELETE,
        RESTORE,
        RENAME,
        MOVE,
        SET_TYPE,
        SET_FIELD,
        SET_AUTHOR,
        SET_WEIGHT,
        ADD_RESTRICTION,
        REMOVE_RESTRICTION,
        SET_RESTRICTION_FIELD,
        SET_DEPTH,
        GO_TO,
        SWITCH_SIDE,
        MIRROR_NEARBY,
        MIRROR_ALL,
        RESET_PAIRS,
        PLAYTEST,
        EXPORT,
        SAVE_TO_MOD
    }

    public static final Type<ECSBBuilderActionPayload> TYPE = new Type<>(Echoes.rl("builder_action"));

    public static final StreamCodec<FriendlyByteBuf, ECSBBuilderActionPayload> STREAM_CODEC = StreamCodec.composite(
            NeoForgeStreamCodecs.enumCodec(Action.class),
            ECSBBuilderActionPayload::action,
            UUIDUtil.STREAM_CODEC,
            ECSBBuilderActionPayload::level,
            ByteBufCodecs.STRING_UTF8,
            ECSBBuilderActionPayload::name,
            ByteBufCodecs.STRING_UTF8,
            ECSBBuilderActionPayload::template,
            ByteBufCodecs.VAR_LONG,
            ECSBBuilderActionPayload::value,
            ECSBBuilderActionPayload::new
    );

    public ECSBBuilderActionPayload(Action action)
    {
        this(action, Util.NIL_UUID, "", "", 0);
    }

    public ECSBBuilderActionPayload(Action action, UUID level)
    {
        this(action, level, "", "", 0);
    }

    public ECSBBuilderActionPayload(Action action, UUID level, long value)
    {
        this(action, level, "", "", value);
    }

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
                BuilderSession.handleAction(sp, this);
        });
    }
}
