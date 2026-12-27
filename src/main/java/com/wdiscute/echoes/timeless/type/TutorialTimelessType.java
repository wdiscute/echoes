package com.wdiscute.echoes.timeless.type;

import com.mojang.serialization.MapCodec;
import com.wdiscute.echoes.registry.ECTimelessTypes;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.DeferredHolder;

public class TutorialTimelessType extends DefaultTimelessType
{
    public static final MapCodec<TutorialTimelessType> CODEC = MapCodec.unit(TutorialTimelessType::new);

    @Override
    public void onPlayerAdded(ServerPlayer player, TimelessInstance instance)
    {
        //display name
        player.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
        player.connection.send(new ClientboundSetSubtitleTextPacket(instance.timelessLevel.getName()));

        //display depth
        player.displayClientMessage(Component.literal("Depth ???"), true);
    }

    @Override
    public void onPlayerDeath(ServerPlayer player, TimelessInstance instance)
    {
        exitTimeless(player);
    }

    @Override
    public void onPortalUsed(ServerLevel sl, TimelessInstance instance, ServerPlayer player)
    {
        TimelessInstance hub = instance.getHub(sl.getServer());

        //not part of a run, leave the timeless
        if (hub == null)
        {
            exitTimeless(player);
            return;
        }

        hub.addPlayer(player);
    }

    @Override
    public boolean isBuildable()
    {
        return false;
    }

    @Override
    public MapCodec<? extends TimelessType> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<TimelessType, TimelessType> getRegistryHolder()
    {
        return ECTimelessTypes.TUTORIAL;
    }
}
