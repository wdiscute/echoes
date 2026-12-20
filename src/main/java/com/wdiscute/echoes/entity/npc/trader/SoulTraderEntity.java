package com.wdiscute.echoes.entity.npc.trader;

import com.wdiscute.echoes.registry.ECParticles;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SoulTraderEntity extends Mob
{
    public static final byte FORGE_EVENT = 70;
    public static final byte CHEER_EVENT = 71;
    public static final byte TAP_EVENT = 72;
    public static final byte TAP_SIDE_EVENT = 73;
    public static final byte TAP_HEAVY_EVENT = 74;

    public final AnimationState forgeAS = new AnimationState();
    public int forgeTicks = 0;

    //idle loop and random fidgets, client only
    public final AnimationState idleAS = new AnimationState();
    public final AnimationState lookAroundAS = new AnimationState();
    public final AnimationState stretchAS = new AnimationState();
    public final AnimationState knockAS = new AnimationState();
    public final AnimationState inspectAS = new AnimationState();
    public final AnimationState spinAS = new AnimationState();
    public final AnimationState backflipAS = new AnimationState();
    public final AnimationState hideDiamondAS = new AnimationState();
    public int fidgetTicks = 0;

    //hands up with confetti on a temper rank up, client only
    public final AnimationState cheerAS = new AnimationState();
    public int cheerTicks = 0;
    public boolean cheerQueued = false;

    //single hammer tap for a temper strike, client only
    public final AnimationState tapAS = new AnimationState();
    public final AnimationState tapSideAS = new AnimationState();
    public final AnimationState tapHeavyAS = new AnimationState();
    public int tapTicks = 0;

    public SoulTraderEntity(EntityType<? extends Mob> type, Level level)
    {
        super(type, level);
    }

    //spawned by the gleemslate anvil every time its chunk loads
    @Override
    public boolean shouldBeSaved()
    {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer)
    {
        return false;
    }

    @Override
    public void handleEntityEvent(byte id)
    {
        if (id == FORGE_EVENT)
        {
            forgeAS.start(tickCount);
            forgeTicks = 70;
            stopFidgets();
            stopTaps();
            cheerAS.stop();
            cheerTicks = 0;
        }

        //starts once taps and forging are done
        if (id == CHEER_EVENT)
            cheerQueued = true;

        //taps skipped while forging
        if (id == TAP_EVENT && forgeTicks == 0)
            startTap(tapAS, 14);

        if (id == TAP_SIDE_EVENT && forgeTicks == 0)
            startTap(tapSideAS, 14);

        if (id == TAP_HEAVY_EVENT && forgeTicks == 0)
            startTap(tapHeavyAS, 16);

        super.handleEntityEvent(id);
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
    public boolean hurt(DamageSource source, float amount)
    {
        if(source.getEntity() instanceof Player player)
            player.hurt(player.damageSources().source(DamageTypes.MAGIC), 1);

        return false;
    }

    @Override
    public void tick()
    {
        super.tick();

        //forging animation ends
        if (forgeTicks > 0)
        {
            forgeTicks--;
            if (forgeTicks == 0)
                forgeAS.stop();
        }

        if (level().isClientSide)
            tickIdle();
    }

    private void startTap(AnimationState state, int ticks)
    {
        stopFidgets();
        cheerAS.stop();
        cheerTicks = 0;
        stopTaps();
        state.start(tickCount);
        tapTicks = ticks;
    }

    private void startCheer()
    {
        stopFidgets();
        cheerAS.start(tickCount);
        cheerTicks = 30;
    }

    private void stopTaps()
    {
        tapAS.stop();
        tapSideAS.stop();
        tapHeavyAS.stop();
        tapTicks = 0;
    }

    private void tickIdle()
    {
        //tap ends, starting a queued cheer
        if (tapTicks > 0)
        {
            tapTicks--;
            if (tapTicks == 0)
                stopTaps();
            return;
        }

        //queued cheer
        if (cheerQueued && forgeTicks == 0)
        {
            cheerQueued = false;
            startCheer();
        }

        //cheer, confetti once the hands are up
        if (cheerTicks > 0)
        {
            cheerTicks--;
            if (cheerTicks == 25)
            {
                spawnConfetti(1);
                spawnConfetti(-1);
            }

            if (cheerTicks == 0)
                cheerAS.stop();
            return;
        }

        //breathing loop while not forging
        idleAS.animateWhen(forgeTicks == 0, tickCount);

        //fidget ends
        if (fidgetTicks > 0)
        {
            fidgetTicks--;
            if (fidgetTicks == 0)
                stopFidgets();
            return;
        }

        if (forgeTicks > 0) return;
        if (random.nextInt(300) != 0) return;

        //random fidget, about every 15 seconds
        int pick = random.nextInt(7);
        if (pick == 0)
        {
            lookAroundAS.start(tickCount);
            fidgetTicks = 70;
        }
        else if (pick == 1)
        {
            stretchAS.start(tickCount);
            fidgetTicks = 60;
        }
        else if (pick == 2)
        {
            knockAS.start(tickCount);
            fidgetTicks = 40;
        }
        else if (pick == 3)
        {
            inspectAS.start(tickCount);
            fidgetTicks = 80;
        }
        else if (pick == 4)
        {
            spinAS.start(tickCount);
            fidgetTicks = 30;
        }
        else if (pick == 5)
        {
            backflipAS.start(tickCount);
            fidgetTicks = 30;
        }
        else
        {
            hideDiamondAS.start(tickCount);
            fidgetTicks = 100;
        }
    }

    //burst of confetti up and out from the raised hand on the given side
    private void spawnConfetti(int side)
    {
        Vec3 out = new Vec3(side * 0.35, 0, 0).yRot((float) Math.toRadians(-getYRot()));
        Vec3 hand = position().add(out).add(0, 1.75, 0);

        for (int i = 0; i < 20; i++)
            level().addParticle(ECParticles.CONFETTI.get(), hand.x, hand.y, hand.z, out.x * 2, 1, out.z * 2);
    }

    private void stopFidgets()
    {
        lookAroundAS.stop();
        stretchAS.stop();
        knockAS.stop();
        inspectAS.stop();
        spinAS.stop();
        backflipAS.stop();
        hideDiamondAS.stop();
        fidgetTicks = 0;
    }

    public static AttributeSupplier.Builder createAttributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 67);
    }
}
