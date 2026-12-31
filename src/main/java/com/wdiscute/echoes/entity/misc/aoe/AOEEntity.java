package com.wdiscute.echoes.entity.misc.aoe;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.aoe.AOEStyle;
import com.wdiscute.echoes.aoe.AbstractAOE;
import com.wdiscute.echoes.registry.ECAOEs;
import com.wdiscute.utils.SyncedSavedDataEntity;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class AOEEntity extends Entity implements SyncedSavedDataEntity
{
    public AbstractAOE aoe;

    public AOEEntity(EntityType<?> entityType, Level level)
    {
        super(entityType, level);
    }

    @Override
    public void tick()
    {
        super.tick();

        //server side aoe without a shape has nothing to do
        if (aoe == null)
        {
            if (!level().isClientSide())
                discard();
            return;
        }

        aoe.tick(this);
    }

    //callbacks and linked entity ids dont survive a reload, so never write to disk
    @Override
    public boolean shouldBeSaved()
    {
        return false;
    }

    @Override
    public boolean canCollideWith(Entity entity)
    {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount)
    {
        return false;
    }

    @Override
    public boolean shouldRender(double x, double y, double z)
    {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {

    }

    @Override
    @SuppressWarnings("unchecked")
    protected void addAdditionalSaveData(CompoundTag compound)
    {
        if (aoe == null) return;

        ValueHelper.store("aoe_type", ResourceLocation.CODEC, aoe.getId(), compound);
        ValueHelper.store("aoe", aoe.getCodec(), aoe, compound);
        ValueHelper.store("aoe_tick", Codec.FLOAT, aoe.tickCount, compound);
        ValueHelper.store("aoe_speed", Codec.FLOAT, aoe.speed, compound);
        ValueHelper.store("aoe_style", AOEStyle.CODEC, aoe.style, compound);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound)
    {
        ResourceLocation id = ValueHelper.read("aoe_type", ResourceLocation.CODEC, compound).orElse(Echoes.MISSINGNO);
        Codec<? extends AbstractAOE> codec = ECAOEs.get(id);
        if (codec == null) return;

        aoe = ValueHelper.read("aoe", codec, compound).orElse(null);

        //catch up for players that start tracking mid telegraph
        if (aoe != null)
        {
            aoe.tickCount = ValueHelper.read("aoe_tick", Codec.FLOAT, compound).orElse(0f);
            aoe.speed = ValueHelper.read("aoe_speed", Codec.FLOAT, compound).orElse(1f);
            aoe.style = ValueHelper.read("aoe_style", AOEStyle.CODEC, compound).orElse(AOEStyle.EDGE_FADE);
        }
    }
}
