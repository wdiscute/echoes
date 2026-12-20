package com.wdiscute.echoes.timeless.type;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.wdiscute.echoes.entity.misc.heart.SculkHeartEntity;
import com.wdiscute.echoes.entity.misc.lantern.LanternEntity;
import com.wdiscute.echoes.entity.misc.portal.TimelessPortalEntity;
import com.wdiscute.echoes.entity.misc.specter.SpecterEntity;
import com.wdiscute.echoes.network.ECCBPlaySoundPayload;
import com.wdiscute.echoes.registry.ECTimelessTypes;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.TimelessManager;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

public class DefaultTimelessType extends TimelessType
{
    public static final MapCodec<DefaultTimelessType> CODEC = MapCodec.unit(DefaultTimelessType::new);

    public static final int CLOSING_PORTAL_TICK = 130;

    public int closingSequence = -1;

    public int depth = 0;

    @Override
    public boolean isAnomaly()
    {
        return false;
    }

    @Override
    public int getDepth()
    {
        return depth;
    }

    @Override
    public void onPlayerAdded(ServerPlayer player, TimelessInstance instance)
    {
        //display name
        player.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("echoes." + instance.timelessLevel.id().toLanguageKey())));

        //display depth
        player.displayClientMessage(Component.literal("Depth " + depth), true);
    }

    @Override
    public void onPlayerDeath(ServerPlayer player, TimelessInstance instance)
    {
        turnIntoSpecter(player);

        //spectate a player further ahead in the run
        ServerPlayer ahead = getPlayerAhead(player.serverLevel(), instance);
        if (ahead != null)
            teleportSpectator(player, ahead);
    }

    //alive player in the deepest level of the run past this one, null if none
    private @Nullable ServerPlayer getPlayerAhead(ServerLevel sl, TimelessInstance instance)
    {
        TimelessInstance hub = instance.getHub(sl.getServer());
        if (hub == null) return null;
        if (!(hub.type instanceof HubTimelessType hubType)) return null;

        ServerPlayer ahead = null;
        int aheadDepth = depth;

        for (TimelessInstance runInstance : hubType.getRunInstances(sl.getServer(), hub))
        {
            if (runInstance.type.isAnomaly()) continue;
            if (runInstance.type.getDepth() <= aheadDepth) continue;

            for (ServerPlayer sp : runInstance.getPlayers(sl))
            {
                if (sp.isSpectator()) continue;
                ahead = sp;
                aheadDepth = runInstance.type.getDepth();
            }
        }

        return ahead;
    }

    //moves a spectator and their specter to the target player
    private void teleportSpectator(ServerPlayer player, ServerPlayer target)
    {
        ServerLevel sl = player.serverLevel();
        List<SpecterEntity> specters = sl.getEntitiesOfClass(SpecterEntity.class, player.getBoundingBox().inflate(2), o -> o.player == player);

        player.teleportTo(sl, target.getX(), target.getY(), target.getZ(), Set.of(), target.getYRot(), target.getXRot());
        specters.forEach(o -> o.teleportTo(target.getX(), target.getY(), target.getZ()));

        //timer of the level they're now in
        TimelessInstance targetInstance = TimelessManager.getClosest(sl.getServer(), target.blockPosition());
        if (targetInstance != null)
            targetInstance.syncTime(player);
    }

    @Override
    public void onEntityKilled(ServerLevel sl, TimelessInstance instance, @Nullable Player killer, Entity killedEntity)
    {
        instance.addLoot(sl, killer, killedEntity);
    }

    @Override
    public void onPortalUsed(ServerLevel sl, TimelessInstance instance, ServerPlayer player)
    {
        MinecraftServer server = sl.getServer();
        TimelessInstance hub = instance.getHub(server);

        //not part of a run, leave the timeless
        if (hub == null || !(hub.type instanceof HubTimelessType hubType))
        {
            exitTimeless(player);
            return;
        }

        TimelessInstance nextInstance = hubType.getOrCreateLevel(server, hub, depth + 1);

        markCompleted(instance, player);

        //add player to next instance
        nextInstance.addPlayer(player);

        //add spectators to new instance
        instance.getPlayers(sl)
                .stream()
                .filter(Player::isSpectator)
                .forEach(o ->
                {
                    //set to survival
                    o.setGameMode(GameType.SURVIVAL);
                    nextInstance.addPlayer(o);
                });
    }

    public void onHeartHit(ServerLevel sl, TimelessInstance instance, SculkHeartEntity heartEntity)
    {
        //play sound
        sl.playSound(null, heartEntity.blockPosition(), SoundEvents.SCULK_BLOCK_PLACE, SoundSource.HOSTILE, 1f, 1f);

        //set to rain
        sl.setRainLevel(1);

        if (closingSequence == -1)
            closingSequence = 0;
    }

    private SculkHeartEntity getHeart(ServerLevel sl, TimelessInstance instance)
    {
        List<SculkHeartEntity> list = sl.getEntitiesOfClass(
                SculkHeartEntity.class,
                new AABB(instance.origin).inflate(1000)
        );

        if (!list.isEmpty())
            return list.getFirst();

        return null;
    }

    @Override
    public void tick(ServerLevel sl, TimelessInstance instance)
    {
        //closing sequence logic
        if (closingSequence != -1)
        {
            sl.setRainLevel(sl.getRainLevel(0) + 0.02f);

            //increase closing sequence
            closingSequence++;

            if (closingSequence < 15)
                instance.aura.heartAuraBoost++;

            SculkHeartEntity heart = getHeart(sl, instance);
            if (heart != null)
            {
                //sync closing progress for the core spin
                heart.getEntityData().set(SculkHeartEntity.CLOSING, closingSequence);

                if (closingSequence == 1)
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("shriek", 1, 1));

                if (closingSequence == 20)
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("shriek", 0.4f, 0.8f));

                if (closingSequence == 40)
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("shriek", 1, 1.3f));

                if (closingSequence == 60)
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("shriek", 0.3f, 1f));

                if (closingSequence == 80)
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("shriek", 1, 0.4f));

                if (closingSequence == 100)
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("shriek", 1, 0.5f));

                if (closingSequence == 70)
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("beacon_deactivate", 1, 1f));

                if (closingSequence == 70)
                    instance.aura.submitRing(heart.position(), 50, -1.7f);

                if (closingSequence == 90)
                    instance.aura.submitRing(heart.position(), 50, -1.7f);

                if (closingSequence == 90)
                {
                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("beacon_deactivate", 1, 1f));

                    PacketDistributor.sendToPlayersNear(
                            sl, null, heart.getX(), heart.getY(), heart.getZ(), 1000,
                            new ECCBPlaySoundPayload("beacon_activate", 1, 1f));
                }

                if (closingSequence > CLOSING_PORTAL_TICK - 15)
                    instance.aura.heartAuraBoost--;

                if (closingSequence == CLOSING_PORTAL_TICK)
                {
                    //spawn portal where the heart was
                    float portalYRot = Direction.fromYRot(180 - heart.getYRot()).toYRot();
                    TimelessPortalEntity.spawn(sl, heart.blockPosition().below(), portalYRot);
                }

                if (closingSequence == CLOSING_PORTAL_TICK + 3)
                {
                    //sets phase to finishing (not closed, so it doest get removed)
                    instance.phase = TimelessInstance.Phase.FINISHED;

                    sl.getEntitiesOfClass(LanternEntity.class, new AABB(instance.origin).inflate(1000))
                            .forEach(o -> o.remove(Entity.RemovalReason.DISCARDED));

                    //remove heard
                    heart.remove(Entity.RemovalReason.DISCARDED);
                }
            }

            if (closingSequence > CLOSING_PORTAL_TICK + 30)
                closingSequence = -1;
        }
    }

    @Override
    public void saveAdditional(CompoundTag tag)
    {
        ValueHelper.store("depth", Codec.INT, depth, tag);
    }

    @Override
    public void loadAdditional(CompoundTag tag)
    {
        depth = ValueHelper.read("depth", Codec.INT, tag).orElse(0);
    }

    @Override
    public MapCodec<? extends TimelessType> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<TimelessType, TimelessType> getRegistryHolder()
    {
        return ECTimelessTypes.DEFAULT;
    }
}
