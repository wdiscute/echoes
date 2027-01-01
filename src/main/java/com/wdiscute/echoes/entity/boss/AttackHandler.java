package com.wdiscute.echoes.entity.boss;

import com.wdiscute.echoes.aoe.AbstractAOE;
import com.wdiscute.echoes.entity.misc.aoe.AOEEntity;
import com.wdiscute.utils.SyncedSavedDataEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

public class AttackHandler<T extends Mob>
{
    @SafeVarargs
    public AttackHandler(Attack<T>... attacks)
    {
        this.attacks = Arrays.stream(attacks).toList();
    }

    public List<Attack<T>> attacks;
    public Attack<T> current;
    public float ticks;
    public float lastTicks;
    public Player target;
    public List<UUID> aggroed = new ArrayList<>();
    public List<AOEEntity> aoes = new ArrayList<>();
    private Attack<T> pending;
    //last rolled attack, attacks started with start() dont count
    private Attack<T> last;
    private float lockedYaw;

    //speed is picked up when an attack starts, attackSpeed is the one of the current attack
    public float speed = 1;
    public float attackSpeed = 1;

    //client
    public Attack<T> animated;
    public AnimationState animation = new AnimationState();

    //true once when the attack gets to this tick
    public boolean at(int tick)
    {
        return lastTicks < tick && ticks >= tick;
    }

    //true once every interval, starting on tick 0
    public boolean every(int interval)
    {
        return Math.floor(lastTicks / interval) != Math.floor(ticks / interval);
    }

    //the aoe plays at the attack speed and is removed if the boss dies
    public void spawn(Mob mob, AbstractAOE<?> aoe)
    {
        aoe.speed = attackSpeed;
        aoes.add(aoe.spawn(mob.level()));
    }

    public void spawnAt(Mob mob, AbstractAOE<?> aoe, Vec3 pos)
    {
        aoe.speed = attackSpeed;
        aoes.add(aoe.spawnAt(mob.level(), pos));
    }

    public void removeAOEs()
    {
        aoes.forEach(Entity::discard);
        aoes.clear();
    }

    //client, plays the animation of the attack that started
    public void handleEntityEvent(Mob mob, byte id)
    {
        for (Attack<T> attack : attacks)
        {
            if (attack.attackId == id)
            {
                animated = attack;
                animation.start(mob.tickCount);
            }
        }
    }

    public void aggro(Mob mob, Player player)
    {
        if (aggroed.contains(player.getUUID())) return;

        aggroed.add(player.getUUID());
        if (mob instanceof SyncedSavedDataEntity synced)
            synced.syncSavedData();
    }

    //starts an attack right away, replaces the current one
    public void start(T mob, Attack<T> attack)
    {
        current = attack;
        pending = null;
        ticks = 0;
        lastTicks = -1;
        lockedYaw = mob.getYHeadRot();

        if (attackSpeed != speed)
        {
            attackSpeed = speed;
            if (mob instanceof SyncedSavedDataEntity synced)
                synced.syncSavedData();
        }

        current.onTick.accept(mob);
        mob.level().broadcastEntityEvent(mob, current.attackId);
    }

    public void tick(T mob)
    {
        if (!mob.isAlive()) return;

        aoes.removeIf(Entity::isRemoved);

        //aggro visible players within 16 blocks
        TargetingConditions nearby = TargetingConditions.forCombat().range(16).ignoreInvisibilityTesting();
        for (Player player : mob.level().getNearbyPlayers(nearby, mob, mob.getBoundingBox().inflate(16)))
            aggro(mob, player);

        if (current == null)
        {
            //roll once, keep it while walking/turning
            if (pending == null)
            {
                List<Attack<T>> list = new ArrayList<>(attacks.stream().filter(o -> o.canUse.apply(mob)).toList());
                if (list.isEmpty()) return;

                //never the same attack twice in a row
                if (list.size() > 1)
                    list.remove(last);

                pending = list.get(mob.getRandom().nextInt(list.size()));
            }

            //nearest aggroed player, any distance
            TargetingConditions conditions = TargetingConditions.forCombat().selector(o -> aggroed.contains(o.getUUID()));
            Player player = mob.level().getNearestPlayer(conditions, mob);
            if (player == null)
            {
                mob.getNavigation().stop();
                return;
            }

            //walk closer if out of range
            float distance = mob.distanceTo(player);
            if (distance > pending.range)
            {
                if (hasClearStraightWalk(mob, player))
                {
                    mob.getNavigation().stop();
                    mob.getMoveControl().setWantedPosition(player.getX(), player.getY(), player.getZ(), 0.4);
                }
                else if (mob.getNavigation().isDone() || mob.tickCount % 10 == 0)
                {
                    if (!mob.getNavigation().moveTo(player, 0.4f))
                        mob.getMoveControl().setWantedPosition(player.getX(), player.getY(), player.getZ(), 0.4);
                }

                mob.getLookControl().setLookAt(player, 30, 30);
                return;
            }

            //in range: stop and face the player
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(player, 30, 30);

            double dx = player.getX() - mob.getX();
            double dz = player.getZ() - mob.getZ();
            float targetYaw = (float) (Mth.atan2(dz, dx) * (180 / Math.PI)) - 90f;
            if (Mth.degreesDifferenceAbs(mob.getYHeadRot(), targetYaw) > 5f)
                return; //still turning

            //start attack
            target = player;
            last = pending;
            start(mob, pending);
        }
        else
        {
            //freeze movement and rotation for the whole attack
            mob.getNavigation().stop();
            mob.setXxa(0);
            mob.setZza(0);
            mob.setYRot(lockedYaw);
            mob.setYHeadRot(lockedYaw);
            mob.setYBodyRot(lockedYaw);

            lastTicks = ticks;
            ticks += attackSpeed;
            if (ticks > current.cooldown)
            {
                current.onAttackEnd.accept(mob);
                current = null;
                return;
            }

            current.onTick.accept(mob);
        }
    }

    private static boolean hasClearStraightWalk(Mob mob, Entity target)
    {
        Vec3 delta = target.position().subtract(mob.position());
        double dist = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        if (dist < 0.5) return true;

        AABB box = mob.getBoundingBox();
        int steps = Mth.ceil(dist / 0.5);

        for (int i = 1; i <= steps; i++)
        {
            double f = (double) i / steps;
            AABB moved = box.move(delta.x * f, 0, delta.z * f);

            // wall / obstacle in the way
            if (!mob.level().noCollision(mob, moved)) return false;

            // no ground below -> ledge / pit, let the pathfinder handle it
            if (mob.level().noCollision(mob, moved.move(0, -0.5, 0))) return false;
        }
        return true;
    }

    //cooldown is the whole length of the attack, all times are in ticks at speed 1
    public record Attack<T extends Mob>(byte attackId, int cooldown, float range, Consumer<T> onTick,
                                        Consumer<T> onAttackEnd, Function<T, Boolean> canUse)
    {

    }
}


