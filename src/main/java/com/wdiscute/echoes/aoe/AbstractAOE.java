package com.wdiscute.echoes.aoe;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.entity.misc.aoe.AOEEntity;
import com.wdiscute.utils.Utils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.function.BiConsumer;

public abstract class AbstractAOE<T extends AbstractAOE<T>>
{
    public static final Utils.Duo<Float, Float> CENTER = new Utils.Duo<>(0f, 0f);
    public final int linkedEntityId;
    public final int duration;
    public boolean triggered = false;
    public boolean removed = false;
    public int tickCount;

    public BiConsumer<AOEEntity, T> onRemoved = Utils::nothing;
    public BiConsumer<AOEEntity, List<Entity>> onTrigger = Utils::nothing;

    public AbstractAOE(int entityID, int duration)
    {
        this.linkedEntityId = entityID;
        this.duration = duration;
    }

    public abstract List<Entity> getEntitiesInAOE(AOEEntity entity);

    public void onRemoved(AOEEntity entity)
    {
        onRemoved.accept(entity, (T) this);
    }

    public abstract Codec<T> getCodec();

    public abstract ResourceLocation getId();

    public abstract AOERenderer getRenderer();

    public void tick(AOEEntity aoeEntity)
    {
        tickCount++;

        if(removed)
        {
            onRemoved(aoeEntity);
            aoeEntity.discard();
        }
    }
}
