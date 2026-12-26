package com.wdiscute.echoes.souls;

import com.wdiscute.echoes.item.RotdrawItem;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECDataEntries;
import com.wdiscute.echoes.registry.ECStats;
import com.wdiscute.utils.Utils;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class SoulsAPI
{
    //max distance a player can receive souls from
    public static final float RANGE = 15;

    public static float getSouls(Player player)
    {
        return player.getData(ECDataAttachments.SOULS);
    }

    public static float getMaxSouls(Player player)
    {
        return player.getData(ECDataAttachments.MAX_SOULS);
    }

    //souls an entity type drops on death, from the souls per entity data entry
    public static float getBaseSouls(EntityType<?> type)
    {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return ECDataEntries.SOULS.get()
                .stream()
                .filter(o -> o.first().equals(id))
                .map(Utils.Duo::second)
                .findAny()
                .orElse(0f);
    }

    public static int calculateSouls(Player player, ItemStack weapon, float baseSouls)
    {
        float soulsToSpawn = baseSouls;
        float percentSouls = 1;

        List<PerkInstance> activePerks = Perk.getActivePerks(player, weapon);
        for (PerkInstance activePerk : activePerks)
            soulsToSpawn += activePerk.perk().addFlatSouls(player, weapon, null, activePerk, baseSouls);

        for (PerkInstance activePerk : activePerks)
            percentSouls += activePerk.perk().addPercentSouls(player, weapon, null, activePerk, soulsToSpawn);

        soulsToSpawn *= percentSouls;
        return (int) (player.level().getRandom().nextFloat() < soulsToSpawn % 1 ? soulsToSpawn + 1 : soulsToSpawn);
    }

    //perks claim the souls first, whatever is left is added up to the player's max
    public static void receiveSouls(Player player, float amount)
    {
        SoulReceive receive = new SoulReceive(player, amount);

        for (PerkInstance perk : Perk.getActivePerks(player, player.getMainHandItem()))
        {
            perk.perk().onSoulsReceived(receive, perk);
            if (receive.remaining <= 0) return;
        }

        //rotdraws anywhere in the inventory fill their bolt
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
        {
            if (inventory.getItem(i).getItem() instanceof RotdrawItem)
                RotdrawItem.fill(inventory.getItem(i), receive);

            if (receive.remaining <= 0) return;
        }

        player.setData(ECDataAttachments.SOULS, Math.min(getSouls(player) + receive.remaining, getMaxSouls(player)));
    }

    //souls taken for a cost after the player's perks reduce it
    private static float getReducedCost(Player player, float souls)
    {
        List<PerkInstance> activePerks = Perk.getActivePerks(player, player.getMainHandItem());

        float flatToReduce = 0;
        for (PerkInstance activePerk : activePerks)
            flatToReduce += activePerk.perk().addFlatSoulsReduction(player, activePerk, souls);

        souls = souls - flatToReduce;
        if (souls <= 0)
            return 0;

        float percentToReduce = 0;
        for (PerkInstance activePerk : activePerks)
            percentToReduce += activePerk.perk().addPercentSoulsReduction(player, activePerk, souls);

        percentToReduce = Math.clamp(100 - percentToReduce, 0, 100) / 100f;

        return souls * percentToReduce;
    }

    //if the player can pay a cost, without consuming anything
    public static boolean hasEnoughSouls(Player player, float souls)
    {
        //creative has infinite souls
        if (player.hasInfiniteMaterials())
            return true;

        return getSouls(player) >= getReducedCost(player, souls);
    }

    //returns if souls were consumed. souls are only consumed if player has enough
    public static boolean consumeSouls(Player player, float souls)
    {
        //creative has infinite souls
        if (player.hasInfiniteMaterials())
            return true;

        souls = getReducedCost(player, souls);
        if (souls <= 0)
            return true;

        float newSouls = getSouls(player) - souls;
        if (newSouls >= 0)
        {
            player.setData(ECDataAttachments.SOULS, newSouls);
            player.awardStat(ECStats.SOULS_CONSUMED.get(), Math.round(souls * 10));
            return true;
        }

        return false;
    }

    //souls fly from origin into the players in range, or linger at origin until one comes close
    public static void spawnSouls(ServerLevel level, Vec3 origin, int count)
    {
        if (count <= 0) return;

        List<ServerPlayer> players = getPlayersInRange(level, origin);
        if (players.isEmpty())
        {
            level.addFreshEntity(new LingeringSoulsEntity(level, origin, count));
            return;
        }

        for (int i = 0; i < count; i++)
            sendSoul(level, origin, pickTarget(level.getRandom(), origin, players));
    }

    public static List<ServerPlayer> getPlayersInRange(ServerLevel level, Vec3 origin)
    {
        return level.getPlayers(o -> !o.isSpectator() && o.isAlive() && SoulEndpoint.middleOf(o).distanceTo(origin) < RANGE);
    }

    //closer players are more likely to be picked
    public static ServerPlayer pickTarget(RandomSource random, Vec3 origin, List<ServerPlayer> players)
    {
        float totalWeight = 0;
        for (ServerPlayer player : players)
            totalWeight += getWeight(origin, player);

        float roll = random.nextFloat() * totalWeight;
        for (ServerPlayer player : players)
        {
            roll -= getWeight(origin, player);
            if (roll <= 0) return player;
        }

        return players.getLast();
    }

    private static float getWeight(Vec3 origin, ServerPlayer player)
    {
        return RANGE - (float) Math.max(1, SoulEndpoint.middleOf(player).distanceTo(origin));
    }

    //one soul flying from origin into the player, rewarded when it arrives
    public static void sendSoul(ServerLevel level, Vec3 origin, ServerPlayer target)
    {
        //10 ticks plus 2 per block away, with a bit of spread
        double distance = SoulEndpoint.middleOf(target).distanceTo(origin);
        int duration = 10 + (int) (distance * 2) + (int) Math.min(Math.abs(level.getRandom().nextGaussian()) * 4, 12);

        sendSoulVisual(level, SoulEndpoint.of(origin), SoulEndpoint.of(target), duration, SoundEvents.SOUL_ESCAPE);
        target.getData(ECDataAttachments.PENDING_SOULS).add(duration);
    }

    //soul flying from one point or entity to another, only the visual
    public static void sendSoulVisual(ServerLevel level, SoulEndpoint from, SoulEndpoint to, int duration, @Nullable Holder<SoundEvent> arrivalSound)
    {
        SoulParticleOptions options = new SoulParticleOptions(from, to, duration, Optional.ofNullable(arrivalSound));
        Vec3 pos = from.position();

        //forced, shown at any distance and particle setting
        for (ServerPlayer player : level.players())
            level.sendParticles(player, options, true, pos.x, pos.y, pos.z, 0, 0, 0, 0, 0);
    }

    //counts down the souls flying to the player and rewards the ones that arrived
    public static void tickPendingSouls(Player player)
    {
        List<Integer> pending = player.getData(ECDataAttachments.PENDING_SOULS);
        if (pending.isEmpty()) return;

        pending.replaceAll(o -> o - 1);
        int arrived = (int) pending.stream().filter(o -> o <= 0).count();
        pending.removeIf(o -> o <= 0);

        if (arrived > 0)
            receiveSouls(player, arrived);
    }

    //rewards every soul still flying to the player right away
    public static void receivePendingSouls(Player player)
    {
        List<Integer> pending = player.getData(ECDataAttachments.PENDING_SOULS);
        int count = pending.size();
        pending.clear();

        if (count > 0)
            receiveSouls(player, count);
    }
}
