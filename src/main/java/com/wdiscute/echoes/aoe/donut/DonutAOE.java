package com.wdiscute.echoes.aoe.donut;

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

public class DonutAOE extends AbstractAOE<DonutAOE>
{
    //synced to client
    final int segments;
    final float inner;
    final float size;
    final int linger;

    //not synced
    final List<Utils.Duo<Float, Float>> innerRing;
    final List<Utils.Duo<Float, Float>> outerRing;

    public static final Codec<DonutAOE> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.INT.fieldOf("entity").forGetter(o -> o.linkedEntityId),
                    Codec.INT.fieldOf("duration").forGetter(o -> o.duration),
                    Codec.INT.fieldOf("color").forGetter(o -> o.color),
                    Codec.INT.fieldOf("segments").forGetter(o -> o.segments),
                    Codec.FLOAT.fieldOf("inner").forGetter(o -> o.inner),
                    Codec.FLOAT.fieldOf("size").forGetter(o -> o.size),
                    Codec.INT.fieldOf("linger").forGetter(o -> o.linger)
            ).apply(instance, DonutAOE::new)
    );

    public DonutAOE(int entityId, int duration, int color, int segments, float inner, float size, int linger)
    {
        super(entityId, duration, color);
        this.segments = segments;
        this.inner = inner;
        this.size = size;
        this.linger = linger;

        this.innerRing = makeCircle(inner, segments);
        this.outerRing = makeCircle(inner + size, segments);
    }

    @Override
    public int getLinger()
    {
        return linger;
    }

    @Override
    public List<Entity> getEntitiesInAOE(AOEEntity aoe)
    {
        return getEntitiesInRing(aoe, inner, inner + size);
    }

    @Override
    public Vec3 getRandomPointInAOE(AOEEntity aoe, RandomSource random)
    {
        return getRandomPointInRing(aoe, inner, inner + size, random);
    }

    @Override
    public Vec3 getPoint(float u, float s)
    {
        return getPointOnRing(innerRing, u).lerp(getPointOnRing(outerRing, u), s / size);
    }

    @Override
    public float getSpan()
    {
        return size;
    }

    @Override
    public float getArcLength(float s)
    {
        return (inner + s) * Mth.TWO_PI;
    }

    @Override
    public int getSegments()
    {
        return segments;
    }

    @Override
    public boolean hasInnerEdge()
    {
        return true;
    }

    public static final ResourceLocation ID = Echoes.rl("donut");

    @Override
    public ResourceLocation getId()
    {
        return ID;
    }

    @Override
    public Codec<DonutAOE> getCodec()
    {
        return CODEC;
    }
}
