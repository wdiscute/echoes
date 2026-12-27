package com.wdiscute.echoes.builder;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.timeless.TimelessInventory;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

public record BuilderReturn(ResourceKey<Level> dimension, Vec3 pos, float yRot, float xRot, GameType gameMode, TimelessInventory inventory)
{
    public static final BuilderReturn EMPTY = new BuilderReturn(Level.OVERWORLD, Vec3.ZERO, 0, 0, GameType.CREATIVE, new TimelessInventory(Map.of()));

    public static final Codec<BuilderReturn> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(BuilderReturn::dimension),
                    Vec3.CODEC.fieldOf("pos").forGetter(BuilderReturn::pos),
                    Codec.FLOAT.fieldOf("y_rot").forGetter(BuilderReturn::yRot),
                    Codec.FLOAT.fieldOf("x_rot").forGetter(BuilderReturn::xRot),
                    GameType.CODEC.fieldOf("game_mode").forGetter(BuilderReturn::gameMode),
                    TimelessInventory.CODEC.fieldOf("inventory").forGetter(BuilderReturn::inventory)
            ).apply(instance, BuilderReturn::new)
    );

    //gives back what the player had before entering the builder
    public static void restore(ServerPlayer player)
    {
        BuilderReturn data = player.removeData(ECDataAttachments.BUILDER_RETURN);
        if (data == null) return;

        TimelessInventory.replaceItems(player, data.inventory.inventory());
        player.setGameMode(data.gameMode);
        player.fallDistance = 0;
    }
}
