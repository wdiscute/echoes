package com.wdiscute.echoes.entity.boss.sculkedtrader;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.SculkAura;
import com.wdiscute.echoes.aoe.donut.DonutAOE;
import com.wdiscute.echoes.damage.EchoAttacker;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.registry.ECDamageTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import com.wdiscute.echoes.aoe.AbstractAOE;
import com.wdiscute.echoes.aoe.circle.CircleAOE;
import com.wdiscute.echoes.aoe.cone.ConeAOE;
import com.wdiscute.echoes.aoe.line.LineAOE;
import com.wdiscute.echoes.entity.boss.AttackHandler;
import com.wdiscute.echoes.entity.boss.BossBarInfo;
import com.mojang.serialization.Codec;
import com.wdiscute.utils.SyncedSavedDataEntity;
import com.wdiscute.utils.Utils;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SculkedTraderEntity extends Mob implements Enemy, EchoAttacker, SyncedSavedDataEntity, SculkAura, BossBarInfo
{
    public static final ParticleOptions SCULK_DEBRIS = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SCULK.defaultBlockState());
    public static final int AOE_COLOR = 0xffcc4444;

    //spins around, safe right next to it
    public static final AttackHandler.Attack<SculkedTraderEntity> SPIN = new AttackHandler.Attack<>((byte) 167, 100, 4,
            o ->
            {
                if (o.handler.at(0))
                    o.spawnHit(new DonutAOE(o.getId(), 48, AOE_COLOR, 80, 2, 5, 20), 6, ParticleTypes.SCULK_SOUL, 60, SoundEvents.PLAYER_ATTACK_SWEEP);
                if (o.handler.at(49))
                    o.spawnBurst(ParticleTypes.SCULK_CHARGE_POP, 0, 1, 80, 3, 0.05);
            }, Utils::nothing, o -> true);

    //two handed smack in front, then a ring around it
    public static final AttackHandler.Attack<SculkedTraderEntity> FRONT_SMACK = new AttackHandler.Attack<>((byte) 168, 100, 3,
            o ->
            {
                if (o.handler.at(0))
                    o.spawnHit(new CircleAOE(o.getId(), 48, AOE_COLOR, 24, 4, 3), 6, ParticleTypes.SCULK_SOUL, 30, SoundEvents.STONE_BREAK);
                if (o.handler.at(49))
                    o.spawnBurst(SCULK_DEBRIS, 3, 1, 80, 1.5, 0.1);
                //safe where the smack landed
                if (o.handler.at(51))
                {
                    Vec3 pos = o.position().add(Vec3.directionFromRotation(0, o.getYHeadRot()).scale(3));
                    o.spawnHitAt(new DonutAOE(-1, 8, AOE_COLOR, 40, 4, 8, 0), pos, 6, ParticleTypes.SCULK_SOUL, 100, SoundEvents.SCULK_BLOCK_BREAK);
                }
                if (o.handler.at(60))
                    o.spawnBurst(SCULK_DEBRIS, 3, 1, 80, 1.5, 0.1);
            }, Utils::nothing, o -> true);

    //two wide swings in front, then one behind
    public static final AttackHandler.Attack<SculkedTraderEntity> FRONT_SLASH = new AttackHandler.Attack<>((byte) 169, 90, 4,
            o ->
            {
                if (o.handler.at(0))
                    o.spawnSlash(42, 0, 140, 7, 6);
                if (o.handler.at(45))
                    o.spawnSlash(8, 0, 140, 7, 6);
                if (o.handler.at(56))
                    o.spawnSlash(5, 180, 140, 7, 6);
            }, Utils::nothing, o -> true);

    //long narrow thrust, then a slash behind
    public static final AttackHandler.Attack<SculkedTraderEntity> FRONT_STAB = new AttackHandler.Attack<>((byte) 170, 85, 8,
            o ->
            {
                if (o.handler.at(0))
                    o.spawnStab(42, 13, 2.5f, 8);
                if (o.handler.at(45))
                    o.spawnSlash(5, 180, 140, 7, 6);
            }, Utils::nothing, o -> true);

    //jumps on the target, then a shockwave around the landing
    public static final AttackHandler.Attack<SculkedTraderEntity> LEAP = new AttackHandler.Attack<>((byte) 173, 90, 20,
            o ->
            {
                if (o.handler.at(0))
                    o.startLeap();
                o.tickLeap();
                //-1 is not linked to any entity
                if (o.handler.at(43))
                    o.spawnHitAt(new DonutAOE(-1, 20, AOE_COLOR, 40, 4, 12, 0), o.leapTarget, 5, ParticleTypes.SCULK_SOUL, 160, SoundEvents.SCULK_BLOCK_BREAK);
            }, Utils::nothing, o -> true);

    //ground slam with three rings going outwards
    public static final AttackHandler.Attack<SculkedTraderEntity> SHOCKWAVE = new AttackHandler.Attack<>((byte) 174, 80, 8,
            o ->
            {
                if (o.handler.at(0))
                    o.spawnSlam(30, 4);
                if (o.handler.at(33))
                    o.spawnRing(8, 4);
                if (o.handler.at(44))
                    o.spawnRing(8, 8);
            }, Utils::nothing, o -> true);

    //enraged only, a cross and then a rotated one
    public static final AttackHandler.Attack<SculkedTraderEntity> SCULK_CROSS = new AttackHandler.Attack<>((byte) 175, 80, 10,
            o ->
            {
                if (o.handler.at(0))
                    o.spawnCross(40, 0);
                if (o.handler.at(43))
                    o.spawnCross(8, 45);
            }, Utils::nothing, o -> o.enraged);

    //slash to the left, slash to the right, then a thrust
    public static final AttackHandler.Attack<SculkedTraderEntity> SLASH_COMBO = new AttackHandler.Attack<>((byte) 176, 80, 5,
            o ->
            {
                if (o.handler.at(0))
                    o.spawnSlash(30, -50, 120, 8, 5);
                if (o.handler.at(33))
                    o.spawnSlash(8, 50, 120, 8, 5);
                if (o.handler.at(44))
                    o.spawnStab(8, 14, 3, 7);
            }, Utils::nothing, o -> true);

    //two rings going inwards, then a big slam to run out of
    public static final AttackHandler.Attack<SculkedTraderEntity> COLLAPSE = new AttackHandler.Attack<>((byte) 177, 100, 10,
            o ->
            {
                if (o.handler.at(0))
                    o.spawnRing(30, 8);
                if (o.handler.at(33))
                    o.spawnRing(8, 4);
                if (o.handler.at(44))
                    o.spawnSlam(25, 8);
            }, Utils::nothing, o -> true);

    //plants the sword, a second later four eruptions chase every player
    public static final AttackHandler.Attack<SculkedTraderEntity> ERUPTION = new AttackHandler.Attack<>((byte) 178, 120, 24,
            o ->
            {
                //sword hits the ground
                if (o.handler.at(24))
                {
                    o.spawnBurst(ParticleTypes.SCULK_SOUL, 1.5, 0.2, 20, 0.4, 0.05);
                    o.level().playSound(null, o.getX(), o.getY(), o.getZ(), SoundEvents.MACE_SMASH_GROUND, SoundSource.HOSTILE);
                }
                if (o.handler.at(44))
                    o.spawnEruptions();
                if (o.handler.at(57))
                    o.spawnEruptions();
                if (o.handler.at(70))
                    o.spawnEruptions();
                if (o.handler.at(83))
                    o.spawnEruptions();
            }, Utils::nothing, o -> true);

    //pulls every player standing above the boss down to it, started by tick()
    public static final AttackHandler.Attack<SculkedTraderEntity> PULL = new AttackHandler.Attack<>((byte) 171, 70, 48,
            o ->
            {
                if (o.handler.at(0))
                    o.spawnPulls();
            }, Utils::nothing, o -> false);

    //30% hp, aoes rain on the arena, enraged after, started by tick()
    public static final AttackHandler.Attack<SculkedTraderEntity> SCULK_RAIN = new AttackHandler.Attack<>((byte) 172, 100, 48,
            o -> o.tickSculkRain(),
            o ->
            {
                o.invulnerable = false;
                o.enraged = true;
                o.syncSavedData();
            }, o -> false);

    public AttackHandler<SculkedTraderEntity> handler = new AttackHandler<>(SPIN, FRONT_SMACK, FRONT_SLASH, FRONT_STAB, LEAP,
            SHOCKWAVE, SCULK_CROSS, SLASH_COMBO, COLLAPSE, ERUPTION, PULL, SCULK_RAIN);

    public boolean invulnerable;
    public boolean enraged;
    public Vec3 leapTarget = Vec3.ZERO;
    public List<Entity> hitThisTick = new ArrayList<>();

    //client, boss bar
    public float smoothHealth;
    public float smoothHealthO;

    @Override
    public void tick()
    {
        super.tick();
        if (level().isClientSide())
        {
            smoothHealthO = smoothHealth;
            smoothHealth += (getHealth() - smoothHealth) * 0.15f;
            spawnStateParticles();
            return;
        }

        hitThisTick.clear();

        if (enraged)
            handler.speed = 1.25f;

        //30% hp
        if (!invulnerable && isAlive() && isBelowRainHealth())
        {
            invulnerable = true;
            syncSavedData();
        }

        //waits for the current attack to finish
        if (invulnerable && handler.current == null && isAlive())
            handler.start(this, SCULK_RAIN);

        //players out of reach above
        if (handler.current == null && isAlive())
        {
            List<Player> above = getPlayersAbove();
            if (!above.isEmpty())
            {
                lookAt(EntityAnchorArgument.Anchor.EYES, above.getFirst().getEyePosition());
                handler.start(this, PULL);
            }
        }

        handler.tick(this);
    }

    //circle right around the boss
    private void spawnSlam(int duration, int size)
    {
        spawnHit(new CircleAOE(getId(), duration, AOE_COLOR, 24, size), 6, SCULK_DEBRIS, 15 * size, SoundEvents.MACE_SMASH_GROUND_HEAVY);
    }

    //4 blocks wide ring around the boss
    private void spawnRing(int duration, int inner)
    {
        spawnHit(new DonutAOE(getId(), duration, AOE_COLOR, 40, inner, 4, 0), 6, ParticleTypes.SCULK_SOUL, 10 * inner, SoundEvents.SCULK_BLOCK_BREAK);
    }

    private void spawnSlash(int duration, float yawOffset, float angle, float size, float damage)
    {
        ConeAOE cone = new ConeAOE(getId(), duration, AOE_COLOR, 16, getYHeadRot() + yawOffset, angle, size);
        spawnHit(cone, damage, ParticleTypes.SCULK_CHARGE_POP, 60, SoundEvents.PLAYER_ATTACK_SWEEP);
    }

    private void spawnStab(int duration, float length, float width, float damage)
    {
        LineAOE line = new LineAOE(getId(), duration, AOE_COLOR, getYHeadRot(), length, width);
        spawnHit(line, damage, ParticleTypes.SONIC_BOOM, 5, SoundEvents.PLAYER_ATTACK_STRONG);
    }

    //four lines around the boss
    private void spawnCross(int duration, float yawOffset)
    {
        for (int i = 0; i < 4; i++)
        {
            LineAOE line = new LineAOE(getId(), duration, AOE_COLOR, getYHeadRot() + yawOffset + 90 * i, 14, 2.5f);
            spawnHit(line, 6, ParticleTypes.SCULK_SOUL, 25, SoundEvents.SCULK_BLOCK_BREAK);
        }
    }

    //under every aggroed player
    private void spawnEruptions()
    {
        for (Player player : getPlayersInRange())
            if (handler.aggroed.contains(player.getUUID()))
                spawnGroundAOE(player.position().add(0, 0.5, 0), 10, 2.5f, 5);
    }

    private void spawnPulls()
    {
        for (Player player : getPlayersAbove())
        {
            CircleAOE circle = new CircleAOE(player.getId(), 40, 0xff29dfeb, 16, 1.5f);
            circle.onTrigger = (aoe2, list) ->
            {
                //dropping down in time avoids it
                if (!getPlayersAbove().contains(player)) return;

                circle.spawnParticlesInAOE(aoe2, ParticleTypes.SCULK_SOUL, 20, 0.02);

                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE);

                Vec3 delta = position().subtract(player.position());
                player.setDeltaMovement(delta.x * 0.15, 0.5, delta.z * 0.15);

                //send the push right away
                if (player instanceof ServerPlayer sp)
                    sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
            };
            handler.spawn(this, circle);
        }
    }

    //picks the landing spot and shows it
    private void startLeap()
    {
        Vec3 pos = handler.target.position();
        BlockHitResult ground = clip(pos.add(0, 0.5, 0), pos.subtract(0, 16, 0));

        //jumps in place when the target has no ground below
        leapTarget = position();
        if (ground.getType() != HitResult.Type.MISS)
            leapTarget = ground.getLocation();

        //-1 is not linked to any entity
        spawnHitAt(new CircleAOE(-1, 40, AOE_COLOR, 24, 4), leapTarget, 8, SCULK_DEBRIS, 60, SoundEvents.MACE_SMASH_GROUND_HEAVY);
    }

    //client, shows the invulnerable and enraged states on the boss itself
    private void spawnStateParticles()
    {
        //two spirals going up
        if (invulnerable)
        {
            for (int i = 0; i < 2; i++)
            {
                double angle = tickCount * 0.35 + Math.PI * i;
                double height = tickCount % 20 / 20.0 * getBbHeight();
                level().addParticle(ParticleTypes.SCULK_CHARGE_POP,
                        getX() + Math.cos(angle) * 2, getY() + height, getZ() + Math.sin(angle) * 2, 0, 0.02, 0);
            }
        }

        if (enraged && tickCount % 3 == 0)
            level().addParticle(ParticleTypes.SCULK_SOUL, getRandomX(0.7), getRandomY(), getRandomZ(0.7), 0, 0.05, 0);
    }

    //in the air from tick 21 to 41
    private void tickLeap()
    {
        //take off, jumps lower when the attack is faster
        if (handler.at(21))
        {
            setDeltaMovement(0, 0.8 / handler.attackSpeed, 0);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE);
        }

        //reaches the target when landing
        if (handler.ticks >= 21 && handler.ticks < 41)
        {
            double ticksLeft = Math.max((41 - handler.ticks) / handler.attackSpeed, 1);
            Vec3 delta = leapTarget.subtract(position()).scale(1 / ticksLeft);
            setDeltaMovement(delta.x, getDeltaMovement().y, delta.z);
        }

        if (handler.at(41))
            setDeltaMovement(0, getDeltaMovement().y, 0);
    }

    private void tickSculkRain()
    {
        //around the arena
        if (handler.every(5))
        {
            for (int i = 0; i < 3; i++)
            {
                double radius = Math.sqrt(random.nextDouble()) * 16;
                double angle = random.nextDouble() * 2 * Math.PI;
                Vec3 pos = getEyePosition().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);

                //skip spots behind walls
                if (clip(getEyePosition(), pos).getType() == HitResult.Type.MISS)
                    spawnGroundAOE(pos, 25, 2, 4);
            }
        }

        //under each player
        if (handler.every(10))
            for (Player player : getPlayersInRange())
                spawnGroundAOE(player.position().add(0, 0.5, 0), 25, 2, 4);
    }

    //small aoe on the ground below pos
    private void spawnGroundAOE(Vec3 pos, int duration, float size, float damage)
    {
        BlockHitResult ground = clip(pos, pos.subtract(0, 16, 0));
        if (ground.getType() == HitResult.Type.MISS) return;

        //-1 is not linked to any entity
        CircleAOE circle = new CircleAOE(-1, duration, AOE_COLOR, 16, size);
        spawnHitAt(circle, ground.getLocation(), damage, ParticleTypes.SCULK_SOUL, 8, SoundEvents.SCULK_BLOCK_BREAK);
    }

    private BlockHitResult clip(Vec3 from, Vec3 to)
    {
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
    }

    //within 48 blocks, even behind walls
    private List<Player> getPlayersInRange()
    {
        TargetingConditions conditions = TargetingConditions.forCombat().range(48).ignoreLineOfSight().ignoreInvisibilityTesting();
        List<Player> players = new ArrayList<>();

        for (Player player : level().players())
            if (conditions.test(this, player))
                players.add(player);

        return players;
    }

    //aggroed players more than 2 blocks above the boss
    public List<Player> getPlayersAbove()
    {
        List<Player> above = new ArrayList<>();

        for (Player player : getPlayersInRange())
            if (player.getY() - getY() > 2 && handler.aggroed.contains(player.getUUID()))
                above.add(player);

        return above;
    }

    //flat cloud of particles in front of the boss
    private void spawnBurst(ParticleOptions particle, double forward, double height, int count, double spread, double speed)
    {
        Vec3 pos = position().add(Vec3.directionFromRotation(0, getYHeadRot()).scale(forward));
        if (level() instanceof ServerLevel sl)
            sl.sendParticles(particle, pos.x(), pos.y() + height, pos.z(), count, spread, 0.2, spread, speed);
    }

    private void spawnHit(AbstractAOE<?> aoe, float damage, ParticleOptions particle, int count, SoundEvent sound)
    {
        setHit(aoe, damage, particle, count, sound);
        handler.spawn(this, aoe);
    }

    private void spawnHitAt(AbstractAOE<?> aoe, Vec3 pos, float damage, ParticleOptions particle, int count, SoundEvent sound)
    {
        setHit(aoe, damage, particle, count, sound);
        handler.spawnAt(this, aoe, pos);
    }

    //particles, sound and damage when the aoe triggers
    private void setHit(AbstractAOE<?> aoe, float damage, ParticleOptions particle, int count, SoundEvent sound)
    {
        aoe.onTrigger = (aoe2, list) ->
        {
            aoe.spawnParticlesInAOE(aoe2, particle, count, 0.02);

            level().playSound(null, aoe2.getX(), aoe2.getY(), aoe2.getZ(), sound, SoundSource.HOSTILE);

            for (Entity entity : list)
            {
                if (!(entity instanceof SculkedTraderEntity) && entity instanceof LivingEntity living && !hitThisTick.contains(living))
                {
                    //overlapping aoes only hit once
                    hitThisTick.add(living);
                    new EchoDamage(this, this, ItemStack.EMPTY).bypassInvulnerabilityFrames()
                            .add(ECDamageTypes.SCULK, damage * getDamageMultiplier()).apply(living);
                }
            }
        };
    }

    public float getDamageMultiplier()
    {
        if (enraged) return 1.25f;
        return 1;
    }

    private boolean isBelowRainHealth()
    {
        return !enraged && getHealth() <= getMaxHealth() * 0.3f;
    }

    //void and /kill still kill it
    @Override
    public boolean isInvulnerableTo(DamageSource source)
    {
        if ((invulnerable || isBelowRainHealth()) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        return super.isInvulnerableTo(source);
    }

    @Override
    public boolean hurt(DamageSource source, float amount)
    {
        boolean hurt = super.hurt(source, amount);

        //aggro whoever hit it
        if (hurt && source.getEntity() instanceof Player player)
            handler.aggro(this, player);

        return hurt;
    }

    @Override
    public void die(DamageSource source)
    {
        super.die(source);
        handler.removeAOEs();
    }

    @Override
    public void knockback(double power, double xd, double zd)
    {
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source)
    {
        return false;
    }

    //includes the spear
    @Override
    public AABB getBoundingBoxForCulling()
    {
        return getBoundingBox().inflate(8);
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    public static AttributeSupplier.Builder createAttributes()
    {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200)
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
        handler.handleEntityEvent(this, id);
        super.handleEntityEvent(id);
    }

    @Override
    public void writeSyncedSavedData(CompoundTag tag)
    {
        ValueHelper.store("invulnerable", Codec.BOOL, invulnerable, tag);
        ValueHelper.store("enraged", Codec.BOOL, enraged, tag);
        ValueHelper.store("attack_speed", Codec.FLOAT, handler.attackSpeed, tag);
        ValueHelper.store("aggroed", UUIDUtil.CODEC.listOf(), handler.aggroed, tag);
    }

    @Override
    public void readSyncedSavedData(CompoundTag tag)
    {
        invulnerable = ValueHelper.read("invulnerable", Codec.BOOL, tag).orElse(false);
        enraged = ValueHelper.read("enraged", Codec.BOOL, tag).orElse(false);
        handler.attackSpeed = ValueHelper.read("attack_speed", Codec.FLOAT, tag).orElse(1f);
        handler.aggroed = new ArrayList<>(ValueHelper.read("aggroed", UUIDUtil.CODEC.listOf(), tag).orElse(List.of()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound)
    {
        super.readAdditionalSaveData(compound);
        enraged = ValueHelper.read("enraged", Codec.BOOL, compound).orElse(false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound)
    {
        super.addAdditionalSaveData(compound);
        ValueHelper.store("enraged", Codec.BOOL, enraged, compound);
    }

    @Override
    public float getSculkAura()
    {
        return 12;
    }

    @Override
    public Component getBossName()
    {
        return getDisplayName();
    }

    @Override
    public float getBossHealth()
    {
        return getHealth();
    }

    @Override
    public float getBossMaxHealth()
    {
        return getMaxHealth();
    }

    @Override
    public float getBossSmoothHealth(float partial)
    {
        return Mth.lerp(partial, smoothHealthO, smoothHealth);
    }

    @Override
    public List<UUID> getBossFighters()
    {
        return handler.aggroed;
    }

    //face and the head layer over it
    @Override
    public Portrait getBossPortrait()
    {
        return new Portrait(Echoes.rl("textures/entity/sculked_trader.png"), 128, 128, List.of(
                new PortraitPart(-3.5f, -3.5f, 7, 7, 7, 7),
                new PortraitPart(-4, -4.5f, 8, 44, 8, 5)));
    }

    @Override
    public List<Float> getBossPhases()
    {
        return List.of(0.3f);
    }

    @Override
    public boolean isBossImmune()
    {
        return invulnerable;
    }

    @Override
    public boolean isBossEnraged()
    {
        return enraged;
    }
}