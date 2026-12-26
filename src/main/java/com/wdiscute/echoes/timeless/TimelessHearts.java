package com.wdiscute.echoes.timeless;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.registry.ECDataAttachments;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

public record TimelessHearts(int soulHearts, int soulHP)
{
    public static final TimelessHearts EMPTY = new TimelessHearts(0, 0);

    public static final Codec<TimelessHearts> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.INT.fieldOf("soul_hearts").forGetter(t -> t.soulHearts),
                    Codec.INT.fieldOf("soul_hp").forGetter(t -> t.soulHP)
            ).apply(instance, TimelessHearts::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, TimelessHearts> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, data -> data.soulHearts,
            ByteBufCodecs.INT, data -> data.soulHP,
            TimelessHearts::new
    );

    public static TimelessHearts get(Player player)
    {
        return player.getData(ECDataAttachments.TIMELESS_HEARTS);
    }

    private TimelessHearts withSoulHP(int soulHP)
    {
        return new TimelessHearts(soulHearts, soulHP);
    }

    private TimelessHearts withHearts(int hearts)
    {
        return new TimelessHearts(hearts, soulHP);
    }

    //how much of the damage soul hearts can take, doesn't consume them
    public static int getAbsorbedDamage(Player player, int damage)
    {
        return Math.min(damage, get(player).soulHP);
    }

    public static void consumeSoulHP(Player player, int amount)
    {
        TimelessHearts data = player.getData(ECDataAttachments.TIMELESS_HEARTS);
        player.setData(ECDataAttachments.TIMELESS_HEARTS, data.withSoulHP(Math.max(0, data.soulHP - amount)));
    }

    public static void addHeart(Player player)
    {
        TimelessHearts data = player.getData(ECDataAttachments.TIMELESS_HEARTS);
        player.setData(ECDataAttachments.TIMELESS_HEARTS, data.withHearts(data.soulHearts + 1));
    }

    //soul hp missing to fill every soul heart
    public static int getMissingSoulHP(Player player)
    {
        TimelessHearts data = player.getData(ECDataAttachments.TIMELESS_HEARTS);
        return Math.max(0, data.soulHearts * 2 - data.soulHP);
    }

    public static void healSoulHP(Player player, int amount)
    {
        TimelessHearts data = player.getData(ECDataAttachments.TIMELESS_HEARTS);
        player.setData(ECDataAttachments.TIMELESS_HEARTS, data.withSoulHP(Math.min(data.soulHP + amount, data.soulHearts * 2)));
    }
}
