package com.wdiscute.echoes.entity.misc.totem;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.perk.totem.TotemPerk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class TotemEntity extends Entity
{
    private static final int AREA_INTERVAL = 10;

    public Player player;
    public PerkInstance perkInstance;
    public int cooldown;

    //saved
    public int age;

    public TotemEntity(EntityType<?> entityType, Level level)
    {
        super(entityType, level);
    }

    public void setPerk(PerkInstance perk)
    {
        perkInstance = perk;
    }

    @Override
    public void tick()
    {
        if(perkInstance != null && perkInstance.perk() instanceof TotemPerk perk)
        {
            //break once the duration runs out
            int duration = perk.getDuration(perkInstance);
            if (duration > 0 && age >= duration)
            {
                discard();
                return;
            }

            age++;
            perk.onTick(this, perkInstance);

            //onTick can discard the totem
            if (!isRemoved() && tickCount % AREA_INTERVAL == 0)
                showArea(perk.getAreaParticle(), perk.getRange(perkInstance));
        }

        super.tick();
    }

    //players inside the same circle the area ring shows
    public List<Player> getPlayersInRange(float range)
    {
        return level().getEntitiesOfClass(Player.class, new AABB(blockPosition()).inflate(range),
                o -> o.distanceTo(this) <= range && !o.isSpectator());
    }

    //ring of particles on the ground at the edge of the totem's range
    public void showArea(ParticleOptions particle, float range)
    {
        if (!(level() instanceof ServerLevel sl)) return;

        //about 2 particles per block of circumference
        int points = Math.max(8, (int) (Math.PI * 2 * range * 2));

        for (int i = 0; i < points; i++)
        {
            double angle = Math.PI * 2 * i / points;
            double x = getX() + Math.cos(angle) * range;
            double z = getZ() + Math.sin(angle) * range;
            sl.sendParticles(particle, x, getY() + 0.1, z, 1, 0, 0, 0, 0);
        }
    }

    //burst on an entity the totem just affected
    public void showTrigger(ParticleOptions particle, Entity target)
    {
        if (!(level() instanceof ServerLevel sl)) return;

        sl.sendParticles(particle, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(),
                3, target.getBbWidth() / 2, target.getBbHeight() / 4, target.getBbWidth() / 2, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {

    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compoundTag)
    {
        perkInstance = ValueHelper.read("perk", PerkInstance.CODEC, compoundTag).orElse(null);
        cooldown = ValueHelper.read("cooldown", Codec.INT, compoundTag).orElse(0);
        age = ValueHelper.read("age", Codec.INT, compoundTag).orElse(0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compoundTag)
    {
        ValueHelper.store("perk", PerkInstance.CODEC, perkInstance, compoundTag);
        ValueHelper.store("cooldown", Codec.INT, cooldown, compoundTag);
        ValueHelper.store("age", Codec.INT, age, compoundTag);
    }
}
