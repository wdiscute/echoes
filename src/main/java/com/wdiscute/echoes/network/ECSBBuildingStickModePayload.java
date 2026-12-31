package com.wdiscute.echoes.network;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.item.buildingstick.BuildingStickItem;
import com.wdiscute.echoes.item.buildingstick.BuildingStickSettings;
import com.wdiscute.echoes.registry.ECDataComponents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ECSBBuildingStickModePayload(BuildingStickSettings.Mode mode) implements CustomPacketPayload
{
    public static final Type<ECSBBuildingStickModePayload> TYPE = new Type<>(Echoes.rl("building_stick_mode"));

    public static final StreamCodec<FriendlyByteBuf, ECSBBuildingStickModePayload> STREAM_CODEC = StreamCodec.composite(
            BuildingStickSettings.Mode.STREAM_CODEC,
            ECSBBuildingStickModePayload::mode,
            ECSBBuildingStickModePayload::new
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
            stack.set(ECDataComponents.BUILDING_STICK.get(), new BuildingStickSettings(mode, settings.size(), settings.face(), settings.block(), settings.from(), settings.to()));
        });
    }
}
