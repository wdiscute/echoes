package com.wdiscute.echoes.aoe.circle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.aoe.AbstractAOE;
import com.wdiscute.echoes.entity.misc.aoe.AOEEntity;
import com.wdiscute.utils.Utils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class CircleAOE extends AbstractAOE<CircleAOE>
{
    //synced to client
    final int segments;
    final float size;
    //how far in front of where linked is facing, 0 is centered on it
    final float distance;

    //not synced
    final List<Utils.Duo<Float, Float>> ring;

    public static final Codec<CircleAOE> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.INT.fieldOf("entity").forGetter(o -> o.linkedEntityId),
                    Codec.INT.fieldOf("duration").forGetter(o -> o.duration),
                    Codec.INT.fieldOf("color").forGetter(o -> o.color),
                    Codec.INT.fieldOf("segments").forGetter(o -> o.segments),
                    Codec.FLOAT.fieldOf("size").forGetter(o -> o.size),
                    Codec.FLOAT.fieldOf("distance").forGetter(o -> o.distance)
            ).apply(instance, CircleAOE::new)
    );

    public CircleAOE(int entityId, int duration, int color, int segments, float size)
    {
        this(entityId, duration, color, segments, size, 0);
    }

    public CircleAOE(int entityId, int duration, int color, int segments, float size, float distance)
    {
        super(entityId, duration, color);
        this.segments = segments;
        this.size = size;
        this.distance = distance;

        this.ring = makeCircle(size, segments);
    }

    //only horizontal facing so looking up or down doesnt move it
    @Override
    public Vec3 getCenter(Entity linked, float partial)
    {
        Vec3 facing = Vec3.directionFromRotation(0, linked.getViewYRot(partial));
        return linked.getPosition(partial).add(facing.scale(distance));
    }

    @Override
    public List<Entity> getEntitiesInAOE(AOEEntity aoe)
    {
        return getEntitiesInRing(aoe, 0, size);
    }

    @Override
    public Vec3 getRandomPointInAOE(AOEEntity aoe, RandomSource random)
    {
        return getRandomPointInRing(aoe, 0, size, random);
    }

    @Override
    public Vec3 getPoint(float u, float s)
    {
        return getPointOnRing(ring, u).scale(s / size);
    }

    @Override
    public float getSpan()
    {
        return size;
    }

    @Override
    public float getArcLength(float s)
    {
        return s * Mth.TWO_PI;
    }

    @Override
    public int getSegments()
    {
        return segments;
    }

    public static final ResourceLocation ID = Echoes.rl("circle");

    @Override
    public ResourceLocation getId()
    {
        return ID;
    }

    @Override
    public Codec<CircleAOE> getCodec()
    {
        return CODEC;
    }
}
