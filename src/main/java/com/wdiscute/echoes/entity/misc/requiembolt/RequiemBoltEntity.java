package com.wdiscute.echoes.entity.misc.requiembolt;

import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.entity.misc.bolt.BoltEntity;
import com.wdiscute.echoes.registry.ECEntities;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class RequiemBoltEntity extends BoltEntity
{
    public RequiemBoltEntity(EntityType<? extends RequiemBoltEntity> type, Level level)
    {
        super(type, level);
    }

    public RequiemBoltEntity(Level level, LivingEntity owner, EchoDamage damage)
    {
        super(ECEntities.REQUIEM_BOLT.get(), level, owner, damage, 3);
    }

    @Override
    public ParticleOptions getTrailParticle()
    {
        return ParticleTypes.END_ROD;
    }
}
