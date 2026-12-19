package com.wdiscute.echoes.entity.misc.dummy;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.utils.SyncedSavedDataEntity;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DummyEntity extends Mob implements SyncedSavedDataEntity
{
    public static final Codec<Map<ResourceKey<EchoDamageType>, Float>> HITS_CODEC = Codec.unboundedMap(ResourceKey.codec(Echoes.DAMAGE_TYPE_KEY), Codec.FLOAT);
    public static final int POPUP_MILLIS = 3000;

    //saved
    public float total;
    public long combatStart;
    public long lastHit;

    //damage of the last hit, sent to the client for the numbers
    public Map<ResourceKey<EchoDamageType>, Float> hits = new HashMap<>();

    //client
    public List<Popup> popups = new ArrayList<>();

    public DummyEntity(EntityType<? extends Mob> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes()
    {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount)
    {
        //void and /kill still kill it
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
        {
            super.actuallyHurt(source, amount);
            return;
        }

        if (amount <= 0) return;

        //split between the echo damage types, vanilla damage is physical
        EchoDamage echoDamage = EchoDamage.current();
        if (echoDamage != null && echoDamage.target == this && echoDamage.total() > 0)
        {
            for (Map.Entry<ResourceKey<EchoDamageType>, Float> entry : echoDamage.amounts.entrySet())
                if (entry.getValue() > 0)
                    hits.put(entry.getKey(), entry.getValue() * amount / echoDamage.total());
        }
        else
        {
            hits.put(ECDamageTypes.PHYSICAL, amount);
        }

        //5 seconds without damage starts a new fight
        long now = level().getGameTime();
        if (total == 0 || now - lastHit > 100)
        {
            total = 0;
            combatStart = now;
        }

        total += amount;
        lastHit = now;

        syncSavedData();
        hits.clear();
    }

    //seconds since the first hit, stops at the last hit once the fight ends
    public float getCombatTime(float partialTick)
    {
        float end = lastHit;
        if (level().getGameTime() - lastHit <= 100)
            end = level().getGameTime() + partialTick;

        return (end - combatStart) / 20f;
    }

    public float getDPS(float partialTick)
    {
        return total / Math.max(getCombatTime(partialTick), 1);
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer)
    {
        return false;
    }

    @Override
    public void writeSyncedSavedData(CompoundTag tag)
    {
        ValueHelper.store("total", Codec.FLOAT, total, tag);
        ValueHelper.store("combat_start", Codec.LONG, combatStart, tag);
        ValueHelper.store("last_hit", Codec.LONG, lastHit, tag);
        ValueHelper.store("hits", HITS_CODEC, hits, tag);
    }

    @Override
    public void readSyncedSavedData(CompoundTag tag)
    {
        total = ValueHelper.read("total", Codec.FLOAT, tag).orElse(0f);
        combatStart = ValueHelper.read("combat_start", Codec.LONG, tag).orElse(0L);
        lastHit = ValueHelper.read("last_hit", Codec.LONG, tag).orElse(0L);
        hits = ValueHelper.read("hits", HITS_CODEC, tag).orElse(Map.of());
    }

    //a number for every damage type of the hit, each on the lowest free row
    @Override
    public void onSavedDataSynced()
    {
        for (Map.Entry<ResourceKey<EchoDamageType>, Float> entry : hits.entrySet())
        {
            int row = 0;
            while (isRowUsed(row))
                row++;

            popups.add(new Popup(entry.getKey(), entry.getValue(), System.currentTimeMillis(), row));
        }

        hits = new HashMap<>();
    }

    //a number still showing is on this row
    private boolean isRowUsed(int row)
    {
        long now = System.currentTimeMillis();
        for (Popup popup : popups)
            if (popup.row() == row && now - popup.time() < POPUP_MILLIS)
                return true;

        return false;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound)
    {
        super.readAdditionalSaveData(compound);
        total = ValueHelper.read("total", Codec.FLOAT, compound).orElse(0f);
        combatStart = ValueHelper.read("combat_start", Codec.LONG, compound).orElse(0L);
        lastHit = ValueHelper.read("last_hit", Codec.LONG, compound).orElse(0L);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound)
    {
        super.addAdditionalSaveData(compound);
        ValueHelper.store("total", Codec.FLOAT, total, compound);
        ValueHelper.store("combat_start", Codec.LONG, combatStart, compound);
        ValueHelper.store("last_hit", Codec.LONG, lastHit, compound);
    }

    public record Popup(ResourceKey<EchoDamageType> type, float amount, long time, int row)
    {
    }
}
