package com.wdiscute.echoes.souls;

import com.wdiscute.echoes.registry.ECEntities;
import com.wdiscute.utils.SyncedSavedDataEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class LingeringSoulsEntity extends Entity implements SyncedSavedDataEntity
{
    //ticks before the souls fade away
    public static final int LIFETIME = 600;

    //saved
    public int souls;
    public long spawnTime;

    public LingeringSoulsEntity(EntityType<?> type, Level level)
    {
        super(type, level);
        this.noPhysics = true;
    }

    public LingeringSoulsEntity(Level level, Vec3 pos, int souls)
    {
        this(ECEntities.LINGERING_SOULS.get(), level);
        setPos(pos);
        this.souls = souls;
        this.spawnTime = level.getGameTime();
    }

    public float getAge(float partialTick)
    {
        return level().getGameTime() - spawnTime + partialTick;
    }

    //swirling position of a soul around the center, index spreads them out
    public Vec3 getSoulPosition(int index, float age)
    {
        double radius = 0.5 + (index * 0.618) % 1;
        double angle = index * 2.4 + age * (0.04 + (index % 3) * 0.015);
        double height = Math.sin(age * 0.08 + index) * 0.3;
        return position().add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
    }

    @Override
    public void tick()
    {
        super.tick();

        if (!(level() instanceof ServerLevel sl)) return;

        //fades away
        if (getAge(0) >= LIFETIME)
        {
            sl.sendParticles(ParticleTypes.SOUL, getX(), getY(), getZ(), 10, 0.4, 0.4, 0.4, 0.02);
            discard();
            return;
        }

        List<ServerPlayer> players = SoulsAPI.getPlayersInRange(sl, position());
        if (players.isEmpty()) return;

        //every soul flies off from where it's swirling
        for (int i = 0; i < souls; i++)
            SoulsAPI.sendSoul(sl, getSoulPosition(i, getAge(0)), SoulsAPI.pickTarget(random, position(), players));

        discard();
    }

    @Override
    public AABB getBoundingBoxForCulling()
    {
        return getBoundingBox().inflate(1.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {

    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag)
    {
        souls = tag.getInt("souls");
        spawnTime = tag.getLong("spawn_time");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag)
    {
        tag.putInt("souls", souls);
        tag.putLong("spawn_time", spawnTime);
    }
}
