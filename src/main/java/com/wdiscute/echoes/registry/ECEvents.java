package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.ECConfig;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.TimelessGUILayer;
import com.wdiscute.echoes.entity.boss.sculkedtrader.SculkedTraderEntity;
import com.wdiscute.echoes.entity.boss.sculkedtrader.SculkedTraderRenderer;
import com.wdiscute.echoes.entity.enemy.sculked.SculkedEntity;
import com.wdiscute.echoes.entity.misc.soul.SoulEntity;
import com.wdiscute.echoes.entity.misc.specter.SpecterEntity;
import com.wdiscute.echoes.entity.npc.trader.SoulTraderEntity;
import com.wdiscute.echoes.network.*;
import com.wdiscute.echoes.timeless.SoulsApi;
import com.wdiscute.echoes.timeless.TimelessHearts;
import com.wdiscute.echoes.timeless.TimelessManager;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.entity.misc.heart.SculkHeartEntity;
import com.wdiscute.echoes.upgrades.BlacksmithTrade;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.utils.TeleportTransition;
import com.wdiscute.utils.Utils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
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
    }

    @SubscribeEvent
    public static void timelessTick(EntityJoinLevelEvent event)
    {
        if (event.getLevel().dimension().equals(Echoes.TIMELESS))
            if (event.getEntity() instanceof ExperienceOrb)
                event.setCanceled(true);
    }

    @SubscribeEvent
    public static void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event)
    {
        //if server player in timeless
        if (event.getEntity() instanceof ServerPlayer sp
            && sp.level() instanceof ServerLevel sl
            && sl.dimension().equals(Echoes.TIMELESS))
        {
            //if no instance found
            if (TimelessManager.getClosest(sl.getServer(), sp.blockPosition(), 10000) == null)
            {
                DimensionTransition respawnInfo = sp.findRespawnPositionAndUseSpawnBlock(false, (d) -> {});

                TeleportTransition trans = new TeleportTransition(respawnInfo.newLevel(), respawnInfo.pos(), Vec3.ZERO,
                        respawnInfo.xRot(), respawnInfo.yRot(), (d) -> {});

                if (ECConfig.INVENTORY_SWAP.get())
                    sp.getData(ECDataAttachments.TIMELESS_INVENTORY).swap(sp);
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
    public static void onLivingDamage(LivingDamageEvent.Pre event)
    {
        if (!event.getEntity().level().dimension().equals(Echoes.TIMELESS)) return;

        LivingEntity entityDamaged = event.getEntity();
        Entity damager = event.getSource().getEntity();

        //decrease damage based on soul hearts
        if (entityDamaged instanceof Player player)
        {
            event.setNewDamage(event.getNewDamage() - TimelessHearts.getAbsorbedDamage(player, (int) event.getNewDamage()));

            ItemStack weaponItem = event.getSource().getWeaponItem() == null ? ItemStack.EMPTY : event.getSource().getWeaponItem();

            List<PerkInstance> perks = Perk.getActivePerks(player, weaponItem);

            for (PerkInstance perk : perks)
            {
                float reduceDamage = perk.perk().reduceDamage(player, perk);
                float newDamage = Math.max(0, event.getNewDamage() - reduceDamage);
                event.setNewDamage(newDamage);
            }
        }


        //trigger perks
        if (damager instanceof Player player)
        {
            ItemStack weaponItem = event.getSource().getWeaponItem() == null ? ItemStack.EMPTY : event.getSource().getWeaponItem();

            List<PerkInstance> perks = Perk.getActivePerks(player, weaponItem);

            for (PerkInstance perk : perks)
            {
                float damageToAdd = perk.perk().addDamage(player, weaponItem, entityDamaged, perk);
                event.setNewDamage(event.getNewDamage() + damageToAdd * player.getAttackStrengthScale(0));
            }
        }
    }

    @SubscribeEvent
    public static void addCommand(RegisterCommandsEvent event)
    {
        ECCommands.register(event.getDispatcher(), event.getBuildContext());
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
                //get closest timelessInstance
                TimelessInstance closest = TimelessManager.getClosest(sp.level().getServer(), sp.blockPosition());

                //remove player
                if (closest != null)
                    closest.killPlayer(sp);
                else
                    TimelessManager.getOrCreate(sl.getServer(), UUID.randomUUID()).removePlayer(sp, new ArrayList<>());
            }
            return;
        }
        else
        {
            TimelessInstance closest = TimelessManager.getClosest(sl.getServer(), entityKilled.blockPosition());
            if (closest != null)
                closest.addLoot(sl, killer instanceof Player killerPlayer ? killerPlayer : null, entityKilled);
        }

        Player player = sl.getNearestPlayer(entityKilled, 1000);
        ItemStack weapon = ItemStack.EMPTY;
        List<PerkInstance> perks;

        //if player that killed can be obtained from event
        if (killer instanceof Player playerKiller)
        {
            player = playerKiller;
            weapon = event.getSource().getWeaponItem() == null ? ItemStack.EMPTY : event.getSource().getWeaponItem();
        }

        //get perks to trigger
        if (player == null)
            perks = List.of();
        else
            perks = Perk.getActivePerks(player, weapon);

        //trigger perks
        for (PerkInstance perk : perks)
            perk.perk().onEntityKilled(player, weapon, entityKilled, perk);

        //spawn souls
        if (player != null)
        {
            int souls = SoulsApi.calculateSouls(player, ItemStack.EMPTY,
                    ECDataEntries.SOULS.get()
                            .stream()
                            .filter(o -> o.first().equals(BuiltInRegistries.ENTITY_TYPE.getKey(entityKilled.getType())))
                            .map(Utils.Duo::second)
                            .findAny()
                            .orElse(0f));

            if (souls > 1)
            {
                SoulEntity soulEntity = ECEntities.SOUL.get().spawn(sl, player.blockPosition(), MobSpawnType.TRIGGERED);
                if (soulEntity != null)
                {
                    soulEntity.extraSoulsToSpawn = souls - 1;
                    soulEntity.getEntityData().set(SoulEntity.UUID, player.getUUID());
                }
            }
        }
    }

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event)
    {
        //misc
        event.put(ECEntities.SCULK_HEART.get(), SculkHeartEntity.createAttributes().build());

        //npc
        event.put(ECEntities.SOUL_TRADER.get(), SoulTraderEntity.createAttributes().build());

        //bosses
        event.put(ECEntities.SCULKED_TRADER.get(), SculkedTraderEntity.createAttributes().build());


        //enemies
        event.put(ECEntities.SCULKED.get(), SculkedEntity.createAttributes().build());
        event.put(ECEntities.HOLLOWED.get(), AbstractSkeleton.createAttributes().build());
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event)
    {
        if (event.getEntity().level().dimension().equals(Echoes.TIMELESS))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEntityPlace(BlockEvent.EntityPlaceEvent event)
    {
        if (event.getEntity().level().dimension().equals(Echoes.TIMELESS) && event.getEntity() instanceof Player player && !player.hasInfiniteMaterials())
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

        registrar.playToServer(
                ECSBSpecterAttemptEmotePayload.TYPE,
                ECSBSpecterAttemptEmotePayload.STREAM_CODEC,
                ECSBSpecterAttemptEmotePayload::handle
        );

        registrar.playToClient(
                ECCBSpecterEmotePayload.TYPE,
                ECCBSpecterEmotePayload.STREAM_CODEC,
                ECCBSpecterEmotePayload::handle
        );
    }

    @SubscribeEvent
    public static void addDatapackRegistry(DataPackRegistryEvent.NewRegistry event)
    {
        event.dataPackRegistry(
                Echoes.BLACKSMITH_TRADE_KEY, BlacksmithTrade.CODEC, BlacksmithTrade.CODEC,
                builder -> builder.maxId(1024));
    }

    @SubscribeEvent
    public static void addRegistry(NewRegistryEvent event)
    {
        event.register(Echoes.PERK_REGISTRY);
        event.register(Echoes.ANOMALY_REGISTRY);
        event.register(Echoes.SWAPPER_REGISTRY);
        event.register(Echoes.RESTRICTION_REGISTRY);
    }
}
