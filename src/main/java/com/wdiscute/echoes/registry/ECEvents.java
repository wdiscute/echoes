package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.ECConfig;
import com.wdiscute.echoes.ECTags;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.SculkAura;
import com.wdiscute.echoes.TimelessGUILayer;
import com.wdiscute.echoes.blocks.lantern.EmptySoulLanternBlockEntity;
import com.wdiscute.echoes.builder.BuilderManager;
import com.wdiscute.echoes.builder.BuilderMirror;
import com.wdiscute.echoes.builder.BuilderSession;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.damage.Fester;
import com.wdiscute.echoes.damage.Lacerate;
import com.wdiscute.echoes.entity.boss.sculkedtrader.SculkedTraderEntity;
import com.wdiscute.echoes.entity.boss.sculkedtrader.SculkedTraderRenderer;
import com.wdiscute.echoes.entity.enemy.sculked.SculkedEntity;
import com.wdiscute.echoes.entity.enemy.watcher.WatcherEntity;
import com.wdiscute.echoes.entity.misc.dummy.DummyEntity;
import com.wdiscute.echoes.entity.misc.specter.SpecterEntity;
import com.wdiscute.echoes.entity.npc.trader.SoulTraderEntity;
import com.wdiscute.echoes.network.*;
import com.wdiscute.echoes.souls.SoulEndpoint;
import com.wdiscute.echoes.souls.SoulsAPI;
import com.wdiscute.echoes.timeless.RealityCrumble;
import com.wdiscute.echoes.timeless.TimelessData;
import com.wdiscute.echoes.timeless.TimelessHearts;
import com.wdiscute.echoes.timeless.TimelessInventory;
import com.wdiscute.echoes.timeless.TimelessManager;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.entity.misc.heart.SculkHeartEntity;
import com.wdiscute.echoes.upgrades.BlacksmithEntry;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.utils.TeleportTransition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.NewRegistryEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = Echoes.MOD_ID)
public class ECEvents
{
    @SubscribeEvent
    public static void timelessTick(LevelTickEvent.Post event)
    {
        if (event.getLevel().isClientSide())
        {
            TimelessGUILayer.tick(event.getLevel());
            return;
        }

        ServerLevel sl = (ServerLevel) event.getLevel();

        if (sl.dimension().equals(Echoes.TIMELESS))
            TimelessManager.getSavedData(sl.getServer()).tick(sl);

        //mirror this tick's changes to the sculk side
        if (sl.dimension().equals(Echoes.BUILDER))
        {
            BuilderMirror.applyChanges(sl);
            BuilderManager.get(sl.getServer()).ticking = false;
        }
    }

    @SubscribeEvent
    public static void timelessTick(EntityJoinLevelEvent event)
    {
        if (event.getLevel().dimension().equals(Echoes.TIMELESS))
            if (event.getEntity() instanceof ExperienceOrb)
                event.setCanceled(true);
    }

    @SubscribeEvent
    public static void sculkAuraJoin(EntityJoinLevelEvent event)
    {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        if (!sl.dimension().equals(Echoes.TIMELESS)) return;
        if (!(event.getEntity() instanceof SculkAura)) return;

        //add as an aura source of the instance it's in
        TimelessInstance instance = TimelessManager.getAt(sl.getServer(), event.getEntity().blockPosition());
        if (instance != null)
            instance.aura.sources.add(event.getEntity());
    }

    @SubscribeEvent
    public static void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event)
    {
        //if server player in timeless
        if (event.getEntity() instanceof ServerPlayer sp
            && sp.level() instanceof ServerLevel sl
            && sl.dimension().equals(Echoes.TIMELESS))
        {
            //if not inside any instance
            if (TimelessManager.getClosest(sl.getServer(), sp.blockPosition(), 1000) == null)
            {
                //playtest closed while they were away
                if (sp.hasData(ECDataAttachments.PLAYTEST_RETURN))
                {
                    BuilderSession.endPlaytest(sp);
                    return;
                }

                if (sp.isSpectator())
                    sp.setGameMode(GameType.SURVIVAL);

                DimensionTransition respawnInfo = sp.findRespawnPositionAndUseSpawnBlock(false, (d) -> {});

                TeleportTransition trans = new TeleportTransition(respawnInfo.newLevel(), respawnInfo.pos(), Vec3.ZERO,
                        respawnInfo.xRot(), respawnInfo.yRot(), (d) -> {});

                //timeless loot is lost
                TimelessInventory.takeTimelessItems(sp);

                if (ECConfig.INVENTORY_SWAP.get())
                    sp.getData(ECDataAttachments.TIMELESS_INVENTORY).swap(sp);

                //hide the timer
                TimelessData.setTimeToExit(sp, Long.MAX_VALUE);

                //reality was still crumbling when they left
                if (sp.getData(ECDataAttachments.CRUMBLING) > 0)
                {
                    sp.removeData(ECDataAttachments.CRUMBLING);
                    sp.setHealth(10);
                }

                //lands safely at spawn
                sp.fallDistance = 0;
                sp.setDeltaMovement(Vec3.ZERO);
                trans.teleport(sp);
            }
            else
            {
                SpecterEntity specter = ECEntities.SPECTER.get().spawn(sl, sp.blockPosition(), MobSpawnType.TRIGGERED);
                specter.setPlayer(sp);
            }
        }
    }

    @SubscribeEvent
    public static void builderTick(LevelTickEvent.Pre event)
    {
        if (event.getLevel() instanceof ServerLevel sl && sl.dimension().equals(Echoes.BUILDER))
        {
            BuilderManager.get(sl.getServer()).ticking = true;
            BuilderSession.keepSidesLoaded(sl);
            BuilderSession.sendOverlay(sl);
        }
    }

    @SubscribeEvent
    public static void playerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event)
    {
        if (event.getEntity() instanceof ServerPlayer sp)
            BuilderSession.onChangedDimension(sp);
    }

    @SubscribeEvent
    public static void playerRespawned(PlayerEvent.PlayerRespawnEvent event)
    {
        if (event.getEntity() instanceof ServerPlayer sp)
            BuilderSession.onChangedDimension(sp);
    }

    @SubscribeEvent
    public static void playerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event)
    {
        SoulsAPI.receivePendingSouls(event.getEntity());
    }

    @SubscribeEvent
    public static void playerClone(PlayerEvent.Clone event)
    {
        //souls still flying keep going to the respawned player
        event.getEntity().getData(ECDataAttachments.PENDING_SOULS).addAll(event.getOriginal().getData(ECDataAttachments.PENDING_SOULS));
    }

    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post event)
    {
        //return if not server
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;

        //falling out of the level builder brings them back up
        if (sp.level().dimension().equals(Echoes.BUILDER) && sp.getY() < sp.level().getMinBuildHeight() - 16)
            sp.teleportTo(sp.getX(), 100, sp.getZ());

        //return if not in timeless
        if (!sp.level().dimension().equals(Echoes.TIMELESS)) return;

        //reality crumbled, the death goes through
        if (sp.getData(ECDataAttachments.CRUMBLING) > 0)
            RealityCrumble.tick(sp);
        //falling below the floor kills right away
        else if (sp.getY() < sp.level().getMinBuildHeight() && !sp.isSpectator() && !sp.isCreative())
            sp.hurt(sp.damageSources().fellOutOfWorld(), Float.MAX_VALUE);

        //souls api logic
        SoulsAPI.tickPendingSouls(sp);

        //check forge unlocks once a second
        if (sp.tickCount % 20 == 0)
            BlacksmithEntry.checkUnlocks(sp);

        sp.awardStat(ECStats.TIME_IN_TIMELESS.get());

        //check time advancements once a second
        if (sp.tickCount % 20 == 0)
            ECTriggers.TIME_IN_TIMELESS.get().trigger(sp);
    }

    @SubscribeEvent
    public static void entityTick(EntityTickEvent.Post event)
    {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof LivingEntity le)) return;

        //fester pays out when it ends
        if (le.hasData(ECDataAttachments.FESTER))
            Fester.tick(le);
    }

    @SubscribeEvent
    public static void itemPickup(ItemEntityPickupEvent.Post event)
    {
        if (event.getPlayer() instanceof ServerPlayer sp && event.getOriginalStack().has(ECDataComponents.TIMELESS))
            ECTriggers.PICKED_UP_TIMELESS_LOOT.get().trigger(sp);
    }

    @SubscribeEvent
    public static void emptySoulLantern(PlayerInteractEvent.RightClickBlock event)
    {
        if (!event.getLevel().dimension().equals(Echoes.TIMELESS)) return;
        if (!event.getLevel().getBlockState(event.getPos()).is(Blocks.SOUL_LANTERN)) return;
        if (event.getEntity().isSpectator()) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);

        if (!(event.getLevel() instanceof ServerLevel sl)) return;

        //keeps hanging and waterlogged
        sl.setBlockAndUpdate(event.getPos(), ECBlocks.EMPTY_SOUL_LANTERN.get().withPropertiesOf(sl.getBlockState(event.getPos())));
        sl.playSound(null, event.getPos(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.5F, 1.0F);

        //3 souls plus perks
        if (sl.getBlockEntity(event.getPos()) instanceof EmptySoulLanternBlockEntity be)
        {
            be.pendingSouls = SoulsAPI.calculateSouls(event.getEntity(), ItemStack.EMPTY, 3);
            be.setChanged();
        }
    }

    @SubscribeEvent
    public static void addCommand(RegisterCommandsEvent event)
    {
        ECCommands.register(event.getDispatcher(), event.getBuildContext());
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event)
    {
        if (event.getEntity() instanceof Player) return;

        //mobs in the timeless only drop timeless loot, not their loot tables
        if (event.getEntity().level().dimension().equals(Echoes.TIMELESS))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event)
    {
        if (!event.getEntity().hasData(ECDataAttachments.CRUMBLING)) return;

        //no damage while reality crumbles
        if (event.getEntity().getData(ECDataAttachments.CRUMBLING) > 0)
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDeathEvent(LivingDeathEvent event)
    {
        if (event.getEntity().level().isClientSide()) return;

        LivingEntity entityKilled = event.getEntity();

        //if not in timeless return
        if (!entityKilled.level().dimension().equals(Echoes.TIMELESS)) return;

        Entity killer = event.getSource().getEntity();
        ServerLevel sl = ((ServerLevel) entityKilled.level());

        //if player died
        if (entityKilled instanceof Player)
        {
            entityKilled.setHealth(5);
            entityKilled.fallDistance = 0;
            event.setCanceled(true);

            //if server side
            if (entityKilled instanceof ServerPlayer sp)
            {
                //reality is crumbling, the death goes through once it ends
                if (sp.getData(ECDataAttachments.CRUMBLING) > 0) return;

                sp.awardStat(ECStats.TIMELESS_DEATHS.get());
                ECTriggers.DIED_IN_TIMELESS.get().trigger(sp);
                //get closest timelessInstance
                TimelessInstance closest = TimelessManager.getClosest(sp.level().getServer(), sp.blockPosition());

                //last one alive, reality crumbles first
                if (closest != null && RealityCrumble.isLastAlive(sl, closest, sp))
                {
                    RealityCrumble.start(sl, closest, sp);
                    return;
                }

                //remove player
                if (closest != null)
                    closest.type.onPlayerDeath(sp, closest);
                else
                    TimelessManager.getOrCreate(sl.getServer(), UUID.randomUUID()).removePlayer(sp, new ArrayList<>());
            }
            return;
        }
        else
        {
            TimelessInstance closest = TimelessManager.getClosest(sl.getServer(), entityKilled.blockPosition());
            if (closest != null)
                closest.type.onEntityKilled(sl, closest, killer instanceof Player killerPlayer ? killerPlayer : null, entityKilled);

            if (killer instanceof ServerPlayer killerPlayer)
                killerPlayer.awardStat(ECStats.TIMELESS_KILLS.get());

            //lacerate stacks explode and get claimed by the killer's weapons
            Lacerate.onDeath(entityKilled, killer instanceof Player killerPlayer ? killerPlayer : null);
        }

        //hit that killed it, if it was echo damage
        EchoDamage killingBlow = EchoDamage.current();
        if (killingBlow != null && killingBlow.target != entityKilled)
            killingBlow = null;

        Player player = sl.getNearestPlayer(entityKilled, 1000);
        List<PerkInstance> perks;

        //if player that killed can be obtained from event
        if (killer instanceof Player playerKiller)
            player = playerKiller;

        //kills that weren't a player's hit still credit the closest player, with an empty hit
        if (player != null && (killingBlow == null || killingBlow.getPlayer() != player))
        {
            killingBlow = new EchoDamage(player, null, ItemStack.EMPTY);
            killingBlow.target = entityKilled;
        }

        //get perks to trigger
        if (player == null)
            perks = List.of();
        else
            perks = Perk.getActivePerks(player, killingBlow.weapon);

        //calculate souls with the perks the weapon had when it killed
        int souls = 0;
        if (player != null)
            souls = SoulsAPI.calculateSouls(player, killingBlow.weapon, SoulsAPI.getBaseSouls(entityKilled.getType()));

        //trigger perks
        for (PerkInstance perk : perks)
            perk.perk().onEntityKilled(killingBlow, perk);

        //spawn souls
        SoulsAPI.spawnSouls(sl, SoulEndpoint.middleOf(entityKilled), souls);
    }

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event)
    {
        //misc
        event.put(ECEntities.SCULK_HEART.get(), SculkHeartEntity.createAttributes().build());
        event.put(ECEntities.DUMMY.get(), DummyEntity.createAttributes().build());

        //npc
        event.put(ECEntities.SOUL_TRADER.get(), SoulTraderEntity.createAttributes().build());

        //bosses
        event.put(ECEntities.SCULKED_TRADER.get(), SculkedTraderEntity.createAttributes().build());


        //enemies
        event.put(ECEntities.SCULKED.get(), SculkedEntity.createAttributes().build());
        event.put(ECEntities.HOLLOWED.get(), AbstractSkeleton.createAttributes().build());
        event.put(ECEntities.WATCHER.get(), WatcherEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event)
    {
        if (ECConfig.ALLOW_BLOCK_BREAKING.get()) return;

        if (event.getEntity().level().dimension().equals(Echoes.TIMELESS) && !event.getState().is(ECTags.BREAKABLE_IN_TIMELESS))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEntityPlace(BlockEvent.EntityPlaceEvent event)
    {
        if (ECConfig.ALLOW_BLOCK_PLACING.get()) return;

        if (!(event.getEntity() instanceof Player player)) return;

        if (player.level().dimension().equals(Echoes.TIMELESS) && !player.hasInfiniteMaterials())
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event)
    {
        final PayloadRegistrar registrar = event.registrar("1");

        registrar.playToClient(
                ECCBPlaySoundPayload.TYPE,
                ECCBPlaySoundPayload.STREAM_CODEC,
                ECCBPlaySoundPayload::handle
        );

        registrar.playToClient(
                ECCBMyLevelsPayload.TYPE,
                ECCBMyLevelsPayload.STREAM_CODEC,
                ECCBMyLevelsPayload::handle
        );

        registrar.playToClient(
                ECCBBuilderLevelPayload.TYPE,
                ECCBBuilderLevelPayload.STREAM_CODEC,
                ECCBBuilderLevelPayload::handle
        );

        registrar.playToClient(
                ECCBBuilderOverlayPayload.TYPE,
                ECCBBuilderOverlayPayload.STREAM_CODEC,
                ECCBBuilderOverlayPayload::handle
        );

        registrar.playToClient(
                ECCBLevelFilePayload.TYPE,
                ECCBLevelFilePayload.STREAM_CODEC,
                ECCBLevelFilePayload::handle
        );

        registrar.playToServer(
                ECSBBuilderActionPayload.TYPE,
                ECSBBuilderActionPayload.STREAM_CODEC,
                ECSBBuilderActionPayload::handle
        );

        registrar.playToServer(
                ECSBBuilderPairPayload.TYPE,
                ECSBBuilderPairPayload.STREAM_CODEC,
                ECSBBuilderPairPayload::handle
        );

        registrar.playToServer(
                ECSBLevelFilePayload.TYPE,
                ECSBLevelFilePayload.STREAM_CODEC,
                ECSBLevelFilePayload::handle
        );

        registrar.playToServer(
                ECSBBuildingStickModePayload.TYPE,
                ECSBBuildingStickModePayload.STREAM_CODEC,
                ECSBBuildingStickModePayload::handle
        );

        registrar.playToServer(
                ECSBBuildingStickSizePayload.TYPE,
                ECSBBuildingStickSizePayload.STREAM_CODEC,
                ECSBBuildingStickSizePayload::handle
        );

        registrar.playToServer(
                ECSBSpecterAttemptEmotePayload.TYPE,
                ECSBSpecterAttemptEmotePayload.STREAM_CODEC,
                ECSBSpecterAttemptEmotePayload::handle
        );

        registrar.playToClient(
                ECCBTemperStrikePayload.TYPE,
                ECCBTemperStrikePayload.STREAM_CODEC,
                ECCBTemperStrikePayload::handle
        );

        registrar.playToClient(
                ECCBSpecterEmotePayload.TYPE,
                ECCBSpecterEmotePayload.STREAM_CODEC,
                ECCBSpecterEmotePayload::handle
        );

        registrar.playToClient(
                ECCBRealityCrumblePayload.TYPE,
                ECCBRealityCrumblePayload.STREAM_CODEC,
                ECCBRealityCrumblePayload::handle
        );

        registrar.playToClient(
                ECCBBarrierShatterPayload.TYPE,
                ECCBBarrierShatterPayload.STREAM_CODEC,
                ECCBBarrierShatterPayload::handle
        );

        registrar.playToClient(
                ECCBWispFreedPayload.TYPE,
                ECCBWispFreedPayload.STREAM_CODEC,
                ECCBWispFreedPayload::handle
        );

        registrar.playToServer(
                ECSBWispFreePayload.TYPE,
                ECSBWispFreePayload.STREAM_CODEC,
                ECSBWispFreePayload::handle
        );

        registrar.playToServer(
                ECSBWispIdPayload.TYPE,
                ECSBWispIdPayload.STREAM_CODEC,
                ECSBWispIdPayload::handle
        );
    }

    @SubscribeEvent
    public static void addDatapackRegistry(DataPackRegistryEvent.NewRegistry event)
    {
        event.dataPackRegistry(
                Echoes.BLACKSMITH_ENTRY_KEY, BlacksmithEntry.CODEC, BlacksmithEntry.CODEC,
                builder -> builder.maxId(1024));

        event.dataPackRegistry(
                Echoes.DAMAGE_TYPE_KEY, EchoDamageType.CODEC, EchoDamageType.CODEC);
    }

    @SubscribeEvent
    public static void addRegistry(NewRegistryEvent event)
    {
        event.register(Echoes.PERK_REGISTRY);
        event.register(Echoes.ANOMALY_REGISTRY);
        event.register(Echoes.SWAPPER_REGISTRY);
        event.register(Echoes.RESTRICTION_REGISTRY);
        event.register(Echoes.TIMELESS_TYPE_REGISTRY);
        event.register(Echoes.FORGE_UNLOCK_REGISTRY);
    }
}
