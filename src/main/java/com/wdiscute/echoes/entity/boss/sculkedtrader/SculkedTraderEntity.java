package com.wdiscute.echoes.entity.boss.sculkedtrader;

import com.wdiscute.echoes.aoe.donut.DonutAOE;
import com.wdiscute.echoes.damage.EchoAttacker;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.registry.ECDamageTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import com.wdiscute.echoes.aoe.circle.CircleAOE;
import com.wdiscute.echoes.entity.boss.AttackHandler;
import com.wdiscute.utils.Utils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SculkedTraderEntity extends Mob implements Enemy, EchoAttacker
{
    public static final AttackHandler.Attack SPIN =
            new AttackHandler.Attack((byte) 167, 100, 4,
                    (mob) ->
                    {
                        Level level = mob.level();
                        DonutAOE donut = new DonutAOE(mob.getId(), 48, 0xffcc4444, 80, 2, 5, 20);
                        donut.onTrigger = (aoe2, list) ->
                        {
                            Vec3 position = mob.position();
                            if (level instanceof ServerLevel sl)
                                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, position.x(), position.y() + 1f, position.z(),
                                        20, 3, 0.3f, 3, 0);

                            donut.spawnParticlesInAOE(aoe2, ParticleTypes.SOUL, 60, 0.02);

                            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE);

                            for (Entity entity : list)
                                if (!(entity instanceof SculkedTraderEntity) && entity instanceof LivingEntity living)
                                    new EchoDamage(mob, mob, ItemStack.EMPTY).add(ECDamageTypes.SCULK, 6).apply(living);
                        };
                        donut.spawn(level);

                    }, Utils::nothing, (e) -> false);

    public static final AttackHandler.Attack FRONT_SMACK = new AttackHandler.Attack((byte) 168, 100, 3,
            (mob) ->
            {
                Level level = mob.level();
                CircleAOE circle = new CircleAOE(mob.getId(), 48, 0xffcc4444, 8, 4, 3);
                circle.onTrigger = (aoe2, list) ->
                {
                    Vec3 position = aoe2.position();

                    if (level instanceof ServerLevel sl)
                        sl.sendParticles(ParticleTypes.EXPLOSION, position.x(), position.y() + 1f, position.z(),
                                8, 2.5, 0.7f, 1, 0);

                    circle.spawnParticlesInAOE(aoe2, ParticleTypes.SOUL, 30, 0.02);

                    level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                            SoundEvents.STONE_BREAK, SoundSource.HOSTILE);

                    for (Entity entity : list)
                        if (!(entity instanceof SculkedTraderEntity) && entity instanceof LivingEntity living)
                            new EchoDamage(mob, mob, ItemStack.EMPTY).add(ECDamageTypes.SCULK, 6).apply(living);
                };
                circle.spawn(level);

            }, Utils::nothing, (e) -> true);

    public static final AttackHandler.Attack FRONT_SLASH = new AttackHandler.Attack((byte) 169, 100, 4, Utils::nothing, Utils::nothing, (e) -> false);
    public static final AttackHandler.Attack FRONT_STAB = new AttackHandler.Attack((byte) 170, 100, 4, Utils::nothing, Utils::nothing, (e) -> false);

    public final AnimationState spinAS = new AnimationState();
    public final AnimationState frontSmackAS = new AnimationState();
    public final AnimationState frontSlashAS = new AnimationState();
    public final AnimationState frontStabAS = new AnimationState();

    public AttackHandler handler = new AttackHandler(SPIN, FRONT_SMACK, FRONT_SLASH, FRONT_STAB);

    @Override
    public void tick()
    {
        super.tick();
        if (!level().isClientSide())
            handler.tick(this);
    }

    @Override
    public void knockback(double power, double xd, double zd)
    {
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    public static AttributeSupplier.Builder createAttributes()
    {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 67)
                .add(Attributes.SCALE, 3.0)
                ;
    }

    public SculkedTraderEntity(EntityType<? extends Mob> type, Level level)
    {
        super(type, level);
    }

    @Override
    public ResourceKey<EchoDamageType> getMeleeDamageType()
    {
        return ECDamageTypes.SCULK;
    }

    @Override
    public void handleEntityEvent(byte id)
    {
        if (id == FRONT_SLASH.attackId())
            this.frontSlashAS.start(this.tickCount);

        if (id == FRONT_SMACK.attackId())
            this.frontSmackAS.start(this.tickCount);

        if (id == FRONT_STAB.attackId())
            this.frontStabAS.start(this.tickCount);

        if (id == SPIN.attackId())
            this.spinAS.start(this.tickCount);

        super.handleEntityEvent(id);
    }
}
