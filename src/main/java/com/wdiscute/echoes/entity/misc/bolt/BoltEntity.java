package com.wdiscute.echoes.entity.misc.bolt;

import com.wdiscute.echoes.damage.EchoDamage;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public abstract class BoltEntity extends Projectile
{
    public EchoDamage damage;

    public BoltEntity(EntityType<? extends BoltEntity> type, Level level)
    {
        super(type, level);
        setNoGravity(true);
    }

    public BoltEntity(EntityType<? extends BoltEntity> type, Level level, LivingEntity owner, EchoDamage damage, double speed)
    {
        this(type, level);
        this.damage = damage;
        setOwner(owner);

        Vec3 look = owner.getLookAngle();
        setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
        setDeltaMovement(look.scale(speed));
        updateRotation();
    }

    //particle left behind every tick
    public abstract ParticleOptions getTrailParticle();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
    }

    @Override
    public void tick()
    {
        super.tick();

        if (!level().isClientSide() && (damage == null || tickCount > 40))
        {
            discard();
            return;
        }

        HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hitResult.getType() != HitResult.Type.MISS)
        {
            onHit(hitResult);
            return;
        }

        setPos(position().add(getDeltaMovement()));
        updateRotation();

        if (level().isClientSide())
            level().addParticle(getTrailParticle(), getX(), getY(), getZ(), 0, 0, 0);
    }

    @Override
    protected void updateRotation()
    {
        Vec3 velocity = getDeltaMovement();
        double horizontal = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);

        setYRot((float) (Math.atan2(velocity.x, velocity.z) * (180.0D / Math.PI)));
        setXRot((float) (Math.atan2(velocity.y, horizontal) * (180.0D / Math.PI)));
        yRotO = getYRot();
        xRotO = getXRot();
    }

    @Override
    protected void onHitEntity(EntityHitResult result)
    {
        if (level().isClientSide()) return;

        if (result.getEntity() instanceof LivingEntity entity && damage != null)
            damage.copy().direct(this).apply(entity);

        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result)
    {
        super.onHitBlock(result);

        if (!level().isClientSide())
            discard();
    }
}
