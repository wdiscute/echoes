package com.wdiscute.echoes.aoe;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.entity.misc.aoe.AOEEntity;
import com.wdiscute.echoes.registry.ECEntities;
import com.wdiscute.utils.Utils;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

public abstract class AbstractAOE<T extends AbstractAOE<T>>
{
    //ticks the filled shape takes to fade out after triggering
    public static final int FADE_TICKS = 3;

    //synced to client
    public final int linkedEntityId;
    public final int duration;
    public final int color;

    public boolean triggered = false;
    public boolean removed = false;
    public float tickCount;
    public float speed = 1;
    public AOEStyle style = AOEStyle.EDGE_FADE;

    //server only
    public BiConsumer<AOEEntity, T> onRemoved = Utils::nothing;
    public BiConsumer<AOEEntity, List<Entity>> onTrigger = Utils::nothing;

    public AbstractAOE(int entityID, int duration, int color)
    {
        this.linkedEntityId = entityID;
        this.duration = duration;
        this.color = color;
    }

    public abstract List<Entity> getEntitiesInAOE(AOEEntity entity);

    //random horizontal point inside the aoe, at the aoe's height
    public abstract Vec3 getRandomPointInAOE(AOEEntity entity, RandomSource random);

    public abstract Codec<T> getCodec();

    public abstract ResourceLocation getId();

    //point on the ground relative to the center, u goes around the shape (0 to 1) and s along the fill in blocks
    public abstract Vec3 getPoint(float u, float s);

    //how many blocks the fill travels
    public abstract float getSpan();

    //length in blocks around the shape at s
    public abstract float getArcLength(float s);

    public abstract int getSegments();

    //goes all the way around, without straight sides
    public boolean isClosed()
    {
        return true;
    }

    //blocks to the closest straight side
    public float getSideDistance(float u, float s)
    {
        return Float.MAX_VALUE;
    }

    //has a border where the fill starts
    public boolean hasInnerEdge()
    {
        return false;
    }

    //how far along the sides the outline starts, per block of width
    public float getTipInset()
    {
        return 0;
    }

    //ticks the filled shape stays after triggering, before fading
    public int getLinger()
    {
        return 0;
    }

    //where the aoe sits relative to the linked entity
    public Vec3 getCenter(Entity linked, float partial)
    {
        return linked.getPosition(partial);
    }

    //creates the aoe entity on the linked entity and adds it to the level
    public AOEEntity spawn(Level level)
    {
        AOEEntity aoeEntity = ECEntities.AOE.get().create(level);
        aoeEntity.aoe = this;

        Entity linked = level.getEntity(linkedEntityId);
        if (linked != null)
            aoeEntity.moveTo(getCenter(linked, 1f));

        level.addFreshEntity(aoeEntity);
        return aoeEntity;
    }

    //creates the aoe entity at a fixed position
    public AOEEntity spawnAt(Level level, Vec3 pos)
    {
        AOEEntity aoeEntity = ECEntities.AOE.get().create(level);
        aoeEntity.aoe = this;
        aoeEntity.moveTo(pos);
        level.addFreshEntity(aoeEntity);
        return aoeEntity;
    }

    @SuppressWarnings("unchecked")
    public void tick(AOEEntity aoeEntity)
    {
        tickCount += speed;

        Entity linked = aoeEntity.level().getEntity(linkedEntityId);
        if (linked != null)
            aoeEntity.moveTo(getCenter(linked, 1f));

        if (!triggered && tickCount > duration)
        {
            triggered = true;
            if (!aoeEntity.level().isClientSide())
                onTrigger.accept(aoeEntity, getEntitiesInAOE(aoeEntity));
        }

        if (removed || tickCount >= duration + getLinger() + FADE_TICKS)
        {
            if (!aoeEntity.level().isClientSide())
                onRemoved.accept(aoeEntity, (T) this);
            aoeEntity.discard();
        }
    }

    //0 to 1 as the telegraph fills up
    public float getProgress(float partial)
    {
        return Mth.clamp((tickCount + partial * speed) / duration, 0f, 1f);
    }

    //255 until linger ends, then fades to 0
    public int getFillAlpha(float partial)
    {
        float fade = Mth.clamp((tickCount - duration - getLinger() + partial * speed) / FADE_TICKS, 0f, 1f);
        return (int) (255 * (1f - fade));
    }

    //scatters particles over the whole aoe area, server side
    public void spawnParticlesInAOE(AOEEntity aoeEntity, ParticleOptions particle, int count, double speed)
    {
        if (!(aoeEntity.level() instanceof ServerLevel sl)) return;

        for (int i = 0; i < count; i++)
        {
            Vec3 point = getRandomPointInAOE(aoeEntity, sl.getRandom());
            sl.sendParticles(particle, point.x(), point.y() + 0.1f, point.z(), 1, 0, 0, 0, speed);
        }
    }

    //uniformly random point between inner and outer radius around the aoe
    public static Vec3 getRandomPointInRing(AOEEntity aoe, float inner, float outer, RandomSource random)
    {
        //sqrt so points dont bunch up near the center
        double radius = Math.sqrt(inner * inner + random.nextDouble() * (outer * outer - inner * inner));
        double angle = random.nextDouble() * 2.0 * Math.PI;
        return aoe.position().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
    }

    //entities horizontally between inner and outer radius of the aoe, 2 blocks up and down
    public static List<Entity> getEntitiesInRing(AOEEntity aoe, float inner, float outer)
    {
        double innerSq = inner * inner;
        double outerSq = outer * outer;

        AABB box = aoe.getBoundingBox().inflate(outer, 2, outer);
        List<Entity> entitiesInside = new ArrayList<>();

        for (Entity entity : aoe.level().getEntities(aoe, box))
        {
            double dx = entity.getX() - aoe.getX();
            double dz = entity.getZ() - aoe.getZ();
            double distSq = dx * dx + dz * dz;

            if (distSq >= innerSq && distSq <= outerSq)
                entitiesInside.add(entity);
        }

        return entitiesInside;
    }

    //point on a ring from makeCircle, u goes from 0 to 1
    public static Vec3 getPointOnRing(List<Utils.Duo<Float, Float>> ring, float u)
    {
        float position = u * ring.size();
        int index = Mth.floor(position);
        Utils.Duo<Float, Float> a = ring.get(Math.floorMod(index, ring.size()));
        Utils.Duo<Float, Float> b = ring.get(Math.floorMod(index + 1, ring.size()));
        return new Vec3(
                Mth.lerp(position - index, a.first(), b.first()),
                0,
                Mth.lerp(position - index, a.second(), b.second()));
    }

    public static List<Utils.Duo<Float, Float>> makeCircle(float radius, int segments)
    {
        List<Utils.Duo<Float, Float>> points = new ArrayList<>(segments);
        for (int i = 0; i < segments; i++)
        {
            double angle = -2.0 * Math.PI * i / segments;
            points.add(new Utils.Duo<>(
                    (float) Math.cos(angle) * radius,
                    (float) Math.sin(angle) * radius));
        }
        return points;
    }
}
