package com.wdiscute.echoes.builder;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.timeless.TimelessData;
import com.wdiscute.echoes.timeless.TimelessHearts;
import com.wdiscute.echoes.timeless.TimelessInventory;
import com.wdiscute.echoes.wisps.WispAPI;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

public record PlaytestReturn(ResourceKey<Level> dimension, Vec3 pos, float yRot, float xRot, TimelessInventory inventory, TimelessData data, TimelessHearts hearts,
                             float souls, float maxSouls, List<ResourceLocation> blueprints, Map<ResourceKey<EchoDamageType>, Float> damageDealt, List<ResourceLocation> wisps)
{
    public static final PlaytestReturn EMPTY = new PlaytestReturn(Echoes.BUILDER, Vec3.ZERO, 0, 0, new TimelessInventory(Map.of()), TimelessData.EMPTY, TimelessHearts.EMPTY,
            0, 100, List.of(), Map.of(), List.of());

    public static final Codec<PlaytestReturn> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(PlaytestReturn::dimension),
                    Vec3.CODEC.fieldOf("pos").forGetter(PlaytestReturn::pos),
                    Codec.FLOAT.fieldOf("y_rot").forGetter(PlaytestReturn::yRot),
                    Codec.FLOAT.fieldOf("x_rot").forGetter(PlaytestReturn::xRot),
                    TimelessInventory.CODEC.fieldOf("inventory").forGetter(PlaytestReturn::inventory),
                    TimelessData.CODEC.fieldOf("data").forGetter(PlaytestReturn::data),
                    TimelessHearts.CODEC.fieldOf("hearts").forGetter(PlaytestReturn::hearts),
                    Codec.FLOAT.fieldOf("souls").forGetter(PlaytestReturn::souls),
                    Codec.FLOAT.fieldOf("max_souls").forGetter(PlaytestReturn::maxSouls),
                    ResourceLocation.CODEC.listOf().fieldOf("blueprints").forGetter(PlaytestReturn::blueprints),
                    Codec.unboundedMap(ResourceKey.codec(Echoes.DAMAGE_TYPE_KEY), Codec.FLOAT).fieldOf("damage_dealt").forGetter(PlaytestReturn::damageDealt),
                    ResourceLocation.CODEC.listOf().optionalFieldOf("wisps", List.of()).forGetter(PlaytestReturn::wisps)
            ).apply(instance, PlaytestReturn::new)
    );

    //remembers the player and takes their items
    public static void store(ServerPlayer player)
    {
        player.setData(ECDataAttachments.PLAYTEST_RETURN, new PlaytestReturn(
                player.level().dimension(),
                player.position(),
                player.getYRot(),
                player.getXRot(),
                new TimelessInventory(TimelessInventory.replaceItems(player, Map.of())),
                player.getData(ECDataAttachments.TIMELESS_DATA),
                player.getData(ECDataAttachments.TIMELESS_HEARTS),
                player.getData(ECDataAttachments.SOULS),
                player.getData(ECDataAttachments.MAX_SOULS),
                List.copyOf(player.getData(ECDataAttachments.UNLOCKED_BLUEPRINTS)),
                Map.copyOf(player.getData(ECDataAttachments.DAMAGE_DEALT)),
                List.copyOf(WispAPI.getWisps(player))));

        //every lantern starts full
        WispAPI.reset(player);
    }

    //gives back everything the playtest changed
    public static void restore(ServerPlayer player)
    {
        PlaytestReturn data = player.removeData(ECDataAttachments.PLAYTEST_RETURN);
        if (data == null) return;

        TimelessInventory.replaceItems(player, data.inventory.inventory());
        player.setData(ECDataAttachments.TIMELESS_DATA, data.data);
        player.setData(ECDataAttachments.TIMELESS_HEARTS, data.hearts);
        player.setData(ECDataAttachments.MAX_SOULS, data.maxSouls);
        player.setData(ECDataAttachments.SOULS, data.souls);
        player.setData(ECDataAttachments.UNLOCKED_BLUEPRINTS, data.blueprints);
        player.setData(ECDataAttachments.DAMAGE_DEALT, data.damageDealt);
        player.setData(ECDataAttachments.WISPS, data.wisps);
        player.getData(ECDataAttachments.PENDING_SOULS).clear();
        player.removeData(ECDataAttachments.CRUMBLING);
        player.removeData(ECDataAttachments.HAS_LANTERN);

        player.setGameMode(GameType.CREATIVE);
        player.removeAllEffects();
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.clearFire();
        player.fallDistance = 0;
    }
}
