package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.item.buildingstick.BuildingStickItem;
import com.wdiscute.echoes.item.buildingstick.BuildingStickSettings;
import com.wdiscute.echoes.registry.ECDataComponents;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ECSBBuildingStickSizePayload(int change) implements CustomPacketPayload
{
    public static final Type<ECSBBuildingStickSizePayload> TYPE = new Type<>(Echoes.rl("building_stick_size"));

    public static final StreamCodec<ByteBuf, ECSBBuildingStickSizePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            ECSBBuildingStickSizePayload::change,
            ECSBBuildingStickSizePayload::new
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

            ItemStack stack = sp.getMainHandItem();
            if (!(stack.getItem() instanceof BuildingStickItem))
                return;

            BuildingStickSettings settings = BuildingStickItem.getSettings(stack);
            int size = Mth.clamp(settings.size() + change, 1, BuildingStickSettings.MAX_SIZE);
            stack.set(ECDataComponents.BUILDING_STICK.get(), new BuildingStickSettings(settings.mode(), size, settings.face(), settings.block(), settings.from(), settings.to()));
        });
    }
}
