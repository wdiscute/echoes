package com.wdiscute.echoes.entity.enemy.hollowed;

import com.wdiscute.echoes.SculkAura;
import com.wdiscute.echoes.damage.EchoAttacker;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.registry.ECDamageTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class HollowedEntity extends AbstractSkeleton implements SculkAura, EchoAttacker
{
    @Override
    public ResourceKey<EchoDamageType> getMeleeDamageType()
    {
        return ECDamageTypes.SCULK;
    }

    public HollowedEntity(EntityType<? extends HollowedEntity> type, Level level)
    {
        super(type, level);
        xpReward = 0;
        setDropChance(EquipmentSlot.MAINHAND, 0);
        setDropChance(EquipmentSlot.OFFHAND, 0);
        setDropChance(EquipmentSlot.HEAD, 0);
        setDropChance(EquipmentSlot.BODY, 0);
        setDropChance(EquipmentSlot.LEGS, 0);
        setDropChance(EquipmentSlot.FEET, 0);
        setDropChance(EquipmentSlot.CHEST, 0);
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return SoundEvents.STRAY_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source)
    {
        return SoundEvents.STRAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return SoundEvents.STRAY_DEATH;
    }

    @Override
    protected SoundEvent getStepSound()
    {
        return SoundEvents.STRAY_STEP;
    }

    @Override
    protected AbstractArrow getArrow(ItemStack projectile, float power, ItemStack firingWeapon)
    {
        AbstractArrow arrow = super.getArrow(projectile, power, firingWeapon);
        if (arrow instanceof Arrow)
        {
            ((Arrow) arrow).addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600));
        }

        return arrow;
    }

    @Override
    public float getSculkAura(ServerLevel sl)
    {
        return 3;
    }
}