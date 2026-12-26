package com.wdiscute.echoes.entity.enemy.watcher;

import com.wdiscute.echoes.damage.EchoAttacker;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.utils.SyncedSavedDataEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class WatcherEntity extends Monster implements EchoAttacker, SyncedSavedDataEntity
{
    public static final float RANGE = 24;

    //charging follows the target, locked holds still before shooting
    public static final int CHARGE_TICKS = 100;
    public static final int LOCK_TICKS = 20;
    public static final int FIRED_TICKS = 5;

    public enum State
    {
        IDLE,
        CHARGING,
        LOCKED,
        FIRED
    }

    public State state = State.IDLE;
    public int stateTicks = 0;

    //idle time left before it can start charging, 0 so the first lock on is instant
    private int cooldown = 0;

    //who the beam follows while charging
    public int beamTargetId = -1;

    //where the beam aims while charging, trails behind the target
    public Vec3 aim = Vec3.ZERO;
    public Vec3 aimO = Vec3.ZERO;

    //the server's aim frozen at the end of charging, the shot goes here
    public Vec3 lockedAim = Vec3.ZERO;

    //where the shot ended, already cut short by blocks
    public Vec3 beamEnd = Vec3.ZERO;

    public WatcherEntity(EntityType<? extends Monster> type, Level level)
    {
        super(type, level);
        xpReward = 0;
        setNoGravity(true);
        setDropChance(EquipmentSlot.MAINHAND, 0);
        setDropChance(EquipmentSlot.OFFHAND, 0);
    }

    public static AttributeSupplier.Builder createAttributes()
    {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ARMOR, 0.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, RANGE)
                ;
    }

    @Override
    public ResourceKey<EchoDamageType> getMeleeDamageType()
    {
        return ECDamageTypes.PRISMA;
    }

    @Override
    protected void registerGoals()
    {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick()
    {
        super.tick();

        stateTicks++;

        //aim closes 20% of the gap to the target each tick, on both sides
        aimO = aim;
        if (state == State.CHARGING)
        {
            Entity target = level().getEntity(beamTargetId);
            if (target != null)
                aim = aim.lerp(getAimPoint(target), 0.2);
        }

        //slides onto the locked aim
        if (state == State.LOCKED)
            aim = aim.lerp(lockedAim, 0.35);

        if (level().isClientSide()) return;

        //stop attacking once killed
        if (isDeadOrDying())
        {
            if (state != State.IDLE)
                resetToIdle(0);
            return;
        }

        switch (state)
        {
            case IDLE ->
            {
                if (cooldown > 0) cooldown--;

                LivingEntity target = getTarget();

                //keeps watching the target while waiting
                if (isValidTarget(target))
                    lookAtPoint(target.getEyePosition());

                if (cooldown <= 0 && isValidTarget(target) && hasLineOfSight(target))
                {
                    beamTargetId = target.getId();
                    aim = getAimPoint(target);
                    aimO = aim;
                    setState(State.CHARGING);
                    playSound(SoundEvents.GUARDIAN_ATTACK, 1.5f, 1.2f);
                }
            }

            case CHARGING ->
            {
                //keep charging even without line of sight, only stop if the target is gone
                LivingEntity target = getTarget();
                if (!isValidTarget(target) || target.getId() != beamTargetId)
                {
                    resetToIdle(0);
                    return;
                }

                lookAtPoint(aim);

                //fully charged, freezes the aim and syncs it
                if (stateTicks >= CHARGE_TICKS)
                {
                    lockedAim = aim;
                    setState(State.LOCKED);
                    playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2f, 1.5f);
                }
            }

            case LOCKED ->
            {
                lookAtPoint(lockedAim);

                if (stateTicks >= LOCK_TICKS)
                {
                    beamEnd = clipBeam(lockedAim);
                    fire();
                    setState(State.FIRED);
                }
            }

            case FIRED ->
            {
                if (stateTicks >= FIRED_TICKS)
                    resetToIdle(200 - FIRED_TICKS);
            }
        }
    }

    private boolean isValidTarget(@Nullable LivingEntity target)
    {
        if (target == null || !target.isAlive()) return false;
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) return false;
        return distanceToSqr(target) <= RANGE * RANGE;
    }

    //middle of the body
    public static Vec3 getAimPoint(Entity target)
    {
        return target.position().add(0, target.getBbHeight() * 0.5, 0);
    }

    //extends the aim out to full range and stops at the first block
    public Vec3 clipBeam(Vec3 aimAt)
    {
        Vec3 start = getEyePosition();
        Vec3 dir = aimAt.subtract(start).normalize();
        Vec3 end = start.add(dir.scale(RANGE));

        return level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
    }

    private void fire()
    {
        Vec3 start = getEyePosition();

        //hitscan, only the first entity along the ray gets hit
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level(), this, start, beamEnd,
                getBoundingBox().expandTowards(beamEnd.subtract(start)).inflate(1),
                o -> o instanceof LivingEntity && o.isPickable() && !o.isSpectator() && o != this);

        if (hit != null && hit.getEntity() instanceof LivingEntity living)
        {
            float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
            new EchoDamage(this, this, ItemStack.EMPTY).add(ECDamageTypes.PRISMA, damage).noKnockback().apply(living);
        }

        playSound(SoundEvents.AMETHYST_BLOCK_BREAK, 2f, 0.6f);
        playSound(SoundEvents.GUARDIAN_HURT, 1f, 1.8f);
    }

    private void setState(State newState)
    {
        state = newState;
        stateTicks = 0;
        syncSavedData();
    }

    private void resetToIdle(int newCooldown)
    {
        cooldown = newCooldown;
        beamTargetId = -1;
        setState(State.IDLE);
    }

    private void lookAtPoint(Vec3 point)
    {
        Vec3 diff = point.subtract(getEyePosition());
        double horizontal = Math.sqrt(diff.x * diff.x + diff.z * diff.z);

        float yaw = (float) (Mth.atan2(diff.z, diff.x) * Mth.RAD_TO_DEG) - 90f;
        float pitch = (float) -(Mth.atan2(diff.y, horizontal) * Mth.RAD_TO_DEG);

        setYRot(yaw);
        setYHeadRot(yaw);
        yBodyRot = yaw;
        setXRot(pitch);
    }

    //
    //movement, never moves at all
    //

    @Override
    public void travel(Vec3 travelVector)
    {
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    public void push(Entity entity)
    {
    }

    @Override
    public boolean isPushedByFluid()
    {
        return false;
    }

    @Override
    public void knockback(double strength, double x, double z)
    {
    }

    //
    //sync, only the beam is sent to the client
    //

    @Override
    public void writeSyncedSavedData(CompoundTag tag)
    {
        tag.putInt("state", state.ordinal());
        tag.putInt("state_ticks", stateTicks);
        tag.putInt("beam_target", beamTargetId);
        tag.putDouble("aim_x", aim.x);
        tag.putDouble("aim_y", aim.y);
        tag.putDouble("aim_z", aim.z);
        tag.putDouble("locked_aim_x", lockedAim.x);
        tag.putDouble("locked_aim_y", lockedAim.y);
        tag.putDouble("locked_aim_z", lockedAim.z);
        tag.putDouble("beam_end_x", beamEnd.x);
        tag.putDouble("beam_end_y", beamEnd.y);
        tag.putDouble("beam_end_z", beamEnd.z);
    }

    @Override
    public void readSyncedSavedData(CompoundTag tag)
    {
        State oldState = state;
        state = State.values()[tag.getInt("state")];
        stateTicks = tag.getInt("state_ticks");
        beamTargetId = tag.getInt("beam_target");
        lockedAim = new Vec3(tag.getDouble("locked_aim_x"), tag.getDouble("locked_aim_y"), tag.getDouble("locked_aim_z"));

        //keeps the client aim when charging turns into locked
        if (state != State.LOCKED || oldState != State.CHARGING)
        {
            aim = new Vec3(tag.getDouble("aim_x"), tag.getDouble("aim_y"), tag.getDouble("aim_z"));
            aimO = aim;
        }
        beamEnd = new Vec3(tag.getDouble("beam_end_x"), tag.getDouble("beam_end_y"), tag.getDouble("beam_end_z"));
    }

    //
    //sounds
    //

    @Override
    protected SoundEvent getHurtSound(DamageSource source)
    {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }
}
