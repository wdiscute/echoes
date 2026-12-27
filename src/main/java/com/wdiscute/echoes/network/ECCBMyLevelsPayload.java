package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.builder.BuilderLevel;
import com.wdiscute.echoes.builder.client.BuilderClient;
import com.wdiscute.echoes.timeless.TimelessLevelEntry;
import com.wdiscute.echoes.timeless.type.TimelessType;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.UUID;

public record ECCBMyLevelsPayload(List<Entry> levels, List<TimelessLevelEntry> templates) implements CustomPacketPayload
{
    public record Entry(UUID uuid, String name, TimelessType type, boolean beaten, boolean deleted)
    {
        public static final StreamCodec<FriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC,
                Entry::uuid,
                ByteBufCodecs.STRING_UTF8,
                Entry::name,
                TimelessType.STREAM_CODEC,
                Entry::type,
                ByteBufCodecs.BOOL,
                Entry::beaten,
                ByteBufCodecs.BOOL,
                Entry::deleted,
                Entry::new
        );

        public Entry(BuilderLevel level)
        {
            this(level.uuid, level.name, level.type, level.beaten, level.deletedIn.isPresent());
        }
    }

    public static final Type<ECCBMyLevelsPayload> TYPE = new Type<>(Echoes.rl("my_levels"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ECCBMyLevelsPayload> STREAM_CODEC = StreamCodec.composite(
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list()),
            ECCBMyLevelsPayload::levels,
            TimelessLevelEntry.STREAM_CODEC.apply(ByteBufCodecs.list()),
            ECCBMyLevelsPayload::templates,
            ECCBMyLevelsPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }

    public void handle(IPayloadContext context)
    {
        context.enqueueWork(() -> BuilderClient.openMyLevels(this));
    }
}
