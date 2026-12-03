package com.wdiscute.echoes.aoe.frontcircle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.aoe.AOERenderer;
import com.wdiscute.echoes.aoe.AbstractAOE;
import com.wdiscute.echoes.entity.misc.aoe.AOEEntity;
import com.wdiscute.utils.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class FrontCircleAOE extends AbstractAOE<FrontCircleAOE>
{
    //synced to client
    int color;
    float size;
    int segments;
    float distance;

    //not synced
    List<Utils.Duo<Float, Float>> fullCircle;

    public static final Codec<FrontCircleAOE> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.INT.fieldOf("entity").forGetter(o -> o.linkedEntityId),
                    Codec.INT.fieldOf("duration").forGetter(o -> o.duration),
                    Codec.INT.fieldOf("color").forGetter(o -> o.color),
                    Codec.INT.fieldOf("segments").forGetter(o -> o.segments),
                    Codec.FLOAT.fieldOf("size").forGetter(o -> o.size),
                    Codec.FLOAT.fieldOf("distance").forGetter(o -> o.distance)
            ).apply(instance, FrontCircleAOE::new)
    );

    public FrontCircleAOE(int entityId, int duration, int color, int segments, float size, float distance)
    {
        super(entityId, duration);
        this.color = color;
        this.segments = segments;
        this.size = size;
        this.distance = distance;

        this.fullCircle = makeCircle(size, segments);
    }

    @Override
    public void tick(AOEEntity aoeEntity)
    {
        super.tick(aoeEntity);

        //move in front of where linked its looking
        Entity linked = aoeEntity.level().getEntity(linkedEntityId);
        if(linked != null)
            aoeEntity.moveTo(linked.position().add(linked.getLookAngle().scale(distance)));

        if (!triggered && aoeEntity.tickCount > duration)
        {
            triggered = true;
            if (!aoeEntity.level().isClientSide)
                onTrigger.accept(aoeEntity, getEntitiesInAOE(aoeEntity));
        }

        if (aoeEntity.tickCount >= duration + 3)
            removed = true;
    }

    @Override
    public List<Entity> getEntitiesInAOE(AOEEntity aoe)
    {
        List<Entity> entitiesInside = new ArrayList<>();
        double radiusSq = size * size;

        for (Entity entity : aoe.level().getEntities(aoe, aoe.getBoundingBox().inflate(size, 2, size)))
        {
            if (entity.distanceToSqr(aoe.getX(), entity.getY(), aoe.getZ()) <= radiusSq)
                entitiesInside.add(entity);
        }

        return entitiesInside;
    }

    @Override
    public void onRemoved(AOEEntity entity)
    {
        super.onRemoved(entity);
        onRemoved.accept(entity, this);
    }

    public static final ResourceLocation ID = Echoes.rl("front_circle");

    @Override
    public ResourceLocation getId()
    {
        return ID;
    }

    @Override
    public Codec<FrontCircleAOE> getCodec()
    {
        return CODEC;
    }

    public static final AOERenderer RENDERER = new FrontCircleAOERenderer();
    @Override
    public AOERenderer getRenderer()
    {
        return RENDERER;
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
