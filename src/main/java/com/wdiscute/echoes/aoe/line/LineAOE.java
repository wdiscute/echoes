package com.wdiscute.echoes.aoe.line;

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

public class LineAOE extends AbstractAOE<LineAOE>
{
    //synced to client
    final float yaw;
    final float length;
    final float width;

    //not synced
    final Vec3 facing;
    final Vec3 side;

    public static final Codec<LineAOE> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.INT.fieldOf("entity").forGetter(o -> o.linkedEntityId),
                    Codec.INT.fieldOf("duration").forGetter(o -> o.duration),
                    Codec.INT.fieldOf("color").forGetter(o -> o.color),
                    Codec.FLOAT.fieldOf("yaw").forGetter(o -> o.yaw),
                    Codec.FLOAT.fieldOf("length").forGetter(o -> o.length),
                    Codec.FLOAT.fieldOf("width").forGetter(o -> o.width)
            ).apply(instance, LineAOE::new)
    );

    public LineAOE(int entityId, int duration, int color, float yaw, float length, float width)
    {
        super(entityId, duration, color);
        this.yaw = yaw;
        this.length = length;
        this.width = width;

        this.facing = Vec3.directionFromRotation(0, yaw);
        this.side = Vec3.directionFromRotation(0, yaw + 90);
    }

    @Override
    public List<Entity> getEntitiesInAOE(AOEEntity aoe)
    {
        List<Entity> entitiesInside = new ArrayList<>();

        for (Entity entity : getEntitiesInRing(aoe, 0, length + width))
        {
            Vec3 delta = entity.position().subtract(aoe.position());
            double forward = delta.dot(facing);
            double sideways = Math.abs(delta.dot(side));

            if (forward >= 0 && forward <= length && sideways <= width / 2)
                entitiesInside.add(entity);
        }

        return entitiesInside;
    }

    @Override
    public Vec3 getRandomPointInAOE(AOEEntity aoe, RandomSource random)
    {
        return aoe.position()
                .add(facing.scale(random.nextDouble() * length))
                .add(side.scale((random.nextDouble() - 0.5) * width));
    }

    public static final ResourceLocation ID = Echoes.rl("line");

    @Override
    public ResourceLocation getId()
    {
        return ID;
    }

    @Override
    public Codec<LineAOE> getCodec()
    {
        return CODEC;
    }

    public static final AOERenderer<LineAOE> RENDERER = new LineAOERenderer();

    @Override
    public AOERenderer<LineAOE> getRenderer()
    {
        return RENDERER;
    }
}
