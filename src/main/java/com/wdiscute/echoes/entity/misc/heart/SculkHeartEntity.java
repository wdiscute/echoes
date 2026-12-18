package com.wdiscute.echoes.entity.misc.heart;

import com.wdiscute.echoes.SculkAura;
import com.wdiscute.echoes.registry.ECParticles;
import com.wdiscute.echoes.timeless.TimelessManager;
import com.wdiscute.echoes.timeless.type.DefaultTimelessType;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.Level;

public class SculkHeartEntity extends Mob implements SculkAura
{
    public static final EntityDataAccessor<Integer> CLOSING = SynchedEntityData.defineId(SculkHeartEntity.class, EntityDataSerializers.INT);

    //height of the core cube center above the entity's feet
    public static final double CORE_HEIGHT = 1.425;

    //client only, degrees the core has spun
    public float coreSpin;
    public float coreSpinO;

    public SculkHeartEntity(EntityType<? extends Mob> type, Level level)
    {
        super(type, level);
    }

    @Override
    public boolean canBeCollidedWith()
    {
        return false;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    public boolean canCollideWith(Entity entity)
    {
        return false;
    }

    @Override
    public boolean canBeLeashed()
    {
        return false;
    }

    @Override
    public boolean canBeHitByProjectile()
    {
        return false;
    }

    @Override
    public void knockback(double power, double xd, double zd)
    {
    }

    private static final ProjectileDeflection PROJECTILE_DEFLECTION = (projectile, entity, random) ->
    {
        entity.level().playSound(null, entity, SoundEvents.SCULK_SHRIEKER_SHRIEK, entity.getSoundSource(), 1.0F, 1.0F);
        ProjectileDeflection.REVERSE.deflect(projectile, entity, random);
    };

    @Override
    public ProjectileDeflection deflection(Projectile projectile)
    {
        return PROJECTILE_DEFLECTION;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float damageAmount)
    {
        //if hit by player within 10 blocks, start ending sequence
        if (source.getEntity() instanceof Player player && level() instanceof ServerLevel level)
        {
            float v = player.distanceTo(this);

            if (v <= 10)
            {
                TimelessInstance closest = TimelessManager.getClosest(level.getServer(), blockPosition());
                if (closest != null && closest.phase.equals(TimelessInstance.Phase.ONGOING) && closest.type instanceof DefaultTimelessType defaultType)
                    defaultType.onHeartHit(level, closest, this);
            }
        }

        super.actuallyHurt(source, damageAmount);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(CLOSING, 0);
    }

    @Override
    public void tick()
    {
        super.tick();

        if (level().isClientSide())
        {
            //spin faster the further into the closing sequence
            float progress = Math.min(entityData.get(CLOSING) / (float) DefaultTimelessType.CLOSING_PORTAL_TICK, 1f);
            float speed = 2 + progress * progress * 58;

            coreSpinO = coreSpin;
            coreSpin += speed;

            //particles pulled into the core, rare normally and more and more during closing
            float rate = 0.05f + progress * progress * 3;
            int count = (int) rate;
            if (random.nextFloat() < rate - count)
                count++;

            for (int i = 0; i < count; i++)
            {
                //random direction, 1.5 to 3 blocks out
                double dx = random.nextGaussian();
                double dy = random.nextGaussian();
                double dz = random.nextGaussian();
                double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (length < 0.001)
                    continue;

                double distance = 1.5 + random.nextDouble() * 1.5;
                level().addParticle(ECParticles.SCULK_PULL.get(),
                        getX(), getY() + CORE_HEIGHT, getZ(),
                        dx / length * distance, dy / length * distance, dz / length * distance);
            }

            //wrap to keep float precision
            if (coreSpin > 7200)
            {
                coreSpin -= 7200;
                coreSpinO -= 7200;
            }
        }
    }

    public static AttributeSupplier.Builder createAttributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40000.0F);
    }

    @Override
    public float getSculkAura(ServerLevel sl)
    {
        return 4.5f;
    }
}
