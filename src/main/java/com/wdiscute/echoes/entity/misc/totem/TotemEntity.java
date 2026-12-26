package com.wdiscute.echoes.entity.misc.totem;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.Rarity;
import com.wdiscute.echoes.perk.totem.TotemPerk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.utils.SyncedSavedDataEntity;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TotemEntity extends Entity implements SyncedSavedDataEntity
{
    //ticks for a line to go around the area once
    private static final int AREA_LOOP_TICKS = 40;
    //max distance between particles of a line
    private static final double AREA_SPACING = 0.25;
    //particle lifetime with 1 line, divided by lines + 1
    private static final int AREA_TRAIL_TICKS = 40;

    public Player player;
    //saved, finds the player again after they were gone
    public UUID playerUUID;
    public PerkInstance perkInstance;
    public int cooldown;

    //saved
    public int age;
    public Rarity rarity = Rarity.COMMON;
    //item it was summoned from, rendered floating over the totem
    public ItemStack item = ItemStack.EMPTY;
    //ids of entities affected this tick, sent to the client for particles
    public List<Integer> triggered = new ArrayList<>();

    public TotemEntity(EntityType<?> entityType, Level level)
    {
        super(entityType, level);
    }

    public void setPerk(PerkInstance perk)
    {
        perkInstance = perk;
    }

    @Override
    protected double getDefaultGravity()
    {
        return 0.04;
    }

    @Override
    public void tick()
    {
        applyGravity();
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(0.98));
        if (onGround())
            setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));

        if(perkInstance != null && perkInstance.perk() instanceof TotemPerk perk)
        {
            //client draws the area
            if (level().isClientSide())
            {
                showArea(perk.getAreaParticle(), perk.getRange(perkInstance), rarity.ordinal() + 1);
                super.tick();
                return;
            }

            //break once the duration runs out
            int duration = perk.getDuration(perkInstance);
            if (duration > 0 && age >= duration)
            {
                discard();
                return;
            }

            //owner left or respawned
            if (player != null && player.isRemoved())
                player = null;

            //check if the owner is back
            if (player == null && playerUUID != null)
                player = level().getPlayerByUUID(playerUUID);

            age++;
            perk.onTick(this, perkInstance);

            if (!triggered.isEmpty())
            {
                syncSavedData();
                triggered.clear();
            }
        }

        super.tick();
    }

    //players inside the same circle the area ring shows
    public List<Player> getPlayersInRange(float range)
    {
        return level().getEntitiesOfClass(Player.class, new AABB(blockPosition()).inflate(range),
                o -> o.distanceTo(this) <= range && !o.isSpectator());
    }

    //lines circling the edge of the totem's range, call every tick on the client
    public void showArea(ParticleOptions particle, float range, int lines)
    {
        if (!level().isClientSide()) return;

        double step = Math.PI * 2 / AREA_LOOP_TICKS;

        //shorter trails the more lines there are
        int lifetime = AREA_TRAIL_TICKS / (lines + 1);

        //particles between last tick and this one
        int particlesPerTick = Math.max(1, (int) Math.ceil(step * range / AREA_SPACING));

        for (int line = 0; line < lines; line++)
        {
            //lines are spread evenly around the circle
            double lineOffset = Math.PI * 2 * line / lines;

            for (int i = 0; i < particlesPerTick; i++)
            {
                double angle = (tickCount + (double) i / particlesPerTick) * step + lineOffset;
                double x = getX() + Math.cos(angle) * range;
                double z = getZ() + Math.sin(angle) * range;
                level().addParticle(particle, x, getY() + 0.1, z, lifetime, 0, 0);
            }
        }
    }

    //marks an entity the totem just affected, the client shows a burst on it after the next sync
    public void showTrigger(Entity target)
    {
        triggered.add(target.getId());
    }

    @Override
    public void writeSyncedSavedData(CompoundTag tag)
    {
        SyncedSavedDataEntity.super.writeSyncedSavedData(tag);
        tag.putIntArray("triggered", triggered);
    }

    @Override
    public void readSyncedSavedData(CompoundTag tag)
    {
        SyncedSavedDataEntity.super.readSyncedSavedData(tag);
        for (int id : tag.getIntArray("triggered"))
            triggered.add(id);
    }

    //burst on every entity the server marked as triggered
    @Override
    public void onSavedDataSynced()
    {
        if (perkInstance != null && perkInstance.perk() instanceof TotemPerk perk && perk.getTriggerParticle() != null)
        {
            for (int id : triggered)
            {
                Entity target = level().getEntity(id);
                if (target == null) continue;

                for (int i = 0; i < 2; i++)
                    level().addParticle(perk.getTriggerParticle(),
                            target.getX() + random.nextGaussian() * target.getBbWidth() / 2,
                            target.getY() + target.getBbHeight() / 2 + random.nextGaussian() * target.getBbHeight() / 4,
                            target.getZ() + random.nextGaussian() * target.getBbWidth() / 2,
                            0, 0, 0);
            }
        }

        triggered.clear();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {

    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compoundTag)
    {
        perkInstance = ValueHelper.read("perk", PerkInstance.CODEC, compoundTag).orElse(null);
        cooldown = ValueHelper.read("cooldown", Codec.INT, compoundTag).orElse(0);
        playerUUID = ValueHelper.read("player", UUIDUtil.CODEC, compoundTag).orElse(null);
        age = ValueHelper.read("age", Codec.INT, compoundTag).orElse(0);
        rarity = ValueHelper.read("rarity", Rarity.CODEC, compoundTag).orElse(Rarity.COMMON);
        item = ItemStack.parseOptional(registryAccess(), compoundTag.getCompound("item"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compoundTag)
    {
        ValueHelper.store("perk", PerkInstance.CODEC, perkInstance, compoundTag);
        ValueHelper.store("cooldown", Codec.INT, cooldown, compoundTag);
        if (playerUUID != null)
            ValueHelper.store("player", UUIDUtil.CODEC, playerUUID, compoundTag);
        ValueHelper.store("age", Codec.INT, age, compoundTag);
        ValueHelper.store("rarity", Rarity.CODEC, rarity, compoundTag);
        if (!item.isEmpty())
            compoundTag.put("item", item.save(registryAccess()));
    }
}
