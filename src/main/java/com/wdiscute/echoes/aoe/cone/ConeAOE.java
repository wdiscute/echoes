package com.wdiscute.echoes.aoe.cone;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.aoe.AOERenderer;
import com.wdiscute.echoes.aoe.AbstractAOE;
import com.wdiscute.echoes.entity.misc.aoe.AOEEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class ConeAOE extends AbstractAOE<ConeAOE>
{
    //synced to client
    final int segments;
    final float yaw;
    final float angle;
    final float size;

    //not synced
    final List<Vec3> arc = new ArrayList<>();

    public static final Codec<ConeAOE> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.INT.fieldOf("entity").forGetter(o -> o.linkedEntityId),
                    Codec.INT.fieldOf("duration").forGetter(o -> o.duration),
                    Codec.INT.fieldOf("color").forGetter(o -> o.color),
                    Codec.INT.fieldOf("segments").forGetter(o -> o.segments),
                    Codec.FLOAT.fieldOf("yaw").forGetter(o -> o.yaw),
                    Codec.FLOAT.fieldOf("angle").forGetter(o -> o.angle),
                    Codec.FLOAT.fieldOf("size").forGetter(o -> o.size)
            ).apply(instance, ConeAOE::new)
    );

    public ConeAOE(int entityId, int duration, int color, int segments, float yaw, float angle, float size)
    {
        super(entityId, duration, color);
        this.segments = segments;
        this.yaw = yaw;
        this.angle = angle;
        this.size = size;

        for (int i = 0; i <= segments; i++)
            arc.add(Vec3.directionFromRotation(0, yaw - angle / 2 + angle * i / segments).scale(size));
    }

    @Override
    public List<Entity> getEntitiesInAOE(AOEEntity aoe)
    {
        List<Entity> entitiesInside = new ArrayList<>();
        Vec3 facing = Vec3.directionFromRotation(0, yaw);
        double minDot = Math.cos(Math.toRadians(angle / 2));

        for (Entity entity : getEntitiesInRing(aoe, 0, size))
        {
            Vec3 delta = entity.position().subtract(aoe.position()).multiply(1, 0, 1);

            //right on top of the center always counts
            if (delta.length() < 1 || delta.normalize().dot(facing) >= minDot)
                entitiesInside.add(entity);
        }

        return entitiesInside;
    }

    @Override
    public Vec3 getRandomPointInAOE(AOEEntity aoe, RandomSource random)
    {
        double radius = Math.sqrt(random.nextDouble()) * size;
        float pointYaw = yaw + (random.nextFloat() - 0.5f) * angle;
        return aoe.position().add(Vec3.directionFromRotation(0, pointYaw).scale(radius));
    }

    public static final ResourceLocation ID = Echoes.rl("cone");

    @Override
    public ResourceLocation getId()
    {
        return ID;
    }

    @Override
    public Codec<ConeAOE> getCodec()
    {
        return CODEC;
    }

    public static final AOERenderer<ConeAOE> RENDERER = new ConeAOERenderer();

    @Override
    public AOERenderer<ConeAOE> getRenderer()
    {
        return RENDERER;
    }
}
