package com.wdiscute.echoes.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerGamePacketListenerAccessor
{
    @Accessor("clientIsFloating")
    void echoes$setClientIsFloating(boolean floating);

    @Accessor("aboveGroundTickCount")
    void echoes$setAboveGroundTickCount(int ticks);
}
