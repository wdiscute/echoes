package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.builder.BuilderLevel;
import com.wdiscute.echoes.builder.BuilderMirror;
import com.wdiscute.echoes.builder.BuilderReport;
import com.wdiscute.echoes.builder.client.BuilderClient;
import com.wdiscute.echoes.restrictions.Restriction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ECCBBuilderLevelPayload(ECCBMyLevelsPayload.Entry level, BlockPos size, List<BuilderReport.Check> checks, Map<Block, Block> pairs, Settings settings, boolean onlySettings) implements CustomPacketPayload
{
    public record Settings(String author, int depth, int weight, List<Restriction> restrictions)
    {
        public static final StreamCodec<RegistryFriendlyByteBuf, Settings> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8,
                Settings::author,
                ByteBufCodecs.VAR_INT,
                Settings::depth,
                ByteBufCodecs.VAR_INT,
                Settings::weight,
                ByteBufCodecs.fromCodecWithRegistries(Restriction.CODEC).apply(ByteBufCodecs.list()),
                Settings::restrictions,
                Settings::new
        );
    }

    public static final Type<ECCBBuilderLevelPayload> TYPE = new Type<>(Echoes.rl("builder_level"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ECCBBuilderLevelPayload> STREAM_CODEC = StreamCodec.composite(
            ECCBMyLevelsPayload.Entry.STREAM_CODEC,
            ECCBBuilderLevelPayload::level,
            BlockPos.STREAM_CODEC,
            ECCBBuilderLevelPayload::size,
            BuilderReport.Check.STREAM_CODEC.apply(ByteBufCodecs.list()),
            ECCBBuilderLevelPayload::checks,
            ByteBufCodecs.map(LinkedHashMap::new, ByteBufCodecs.registry(Registries.BLOCK), ByteBufCodecs.registry(Registries.BLOCK)),
            ECCBBuilderLevelPayload::pairs,
            Settings.STREAM_CODEC,
            ECCBBuilderLevelPayload::settings,
            ByteBufCodecs.BOOL,
            ECCBBuilderLevelPayload::onlySettings,
            ECCBBuilderLevelPayload::new
    );

    public ECCBBuilderLevelPayload(BuilderLevel level, BuilderReport report, boolean onlySettings)
    {
        this(new ECCBMyLevelsPayload.Entry(level), report.getSize(), report.getSortedChecks(), BuilderMirror.getPairs(level), new Settings(level.author, level.depth, level.weight, List.copyOf(level.restrictions)), onlySettings);
    }

    @Override
    public Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }

    public void handle(IPayloadContext context)
    {
        context.enqueueWork(() -> BuilderClient.openLevel(this));
    }
}
