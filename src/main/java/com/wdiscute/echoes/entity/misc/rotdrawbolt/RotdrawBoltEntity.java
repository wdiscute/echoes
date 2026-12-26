package com.wdiscute.echoes.entity.misc.rotdrawbolt;

import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.entity.misc.bolt.BoltEntity;
import com.wdiscute.echoes.registry.ECEntities;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class RotdrawBoltEntity extends BoltEntity
{
    public RotdrawBoltEntity(EntityType<? extends RotdrawBoltEntity> type, Level level)
    {
        super(type, level);
    }

    public RotdrawBoltEntity(Level level, LivingEntity owner, EchoDamage damage)
    {
        super(ECEntities.ROTDRAW_BOLT.get(), level, owner, damage, 2.5);
    }

    @Override
    public ParticleOptions getTrailParticle()
    {
        return ParticleTypes.SCULK_CHARGE_POP;
    }
}
