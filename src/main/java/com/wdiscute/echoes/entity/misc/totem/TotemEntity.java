package com.wdiscute.echoes.entity.misc.totem;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.Rarity;
import com.wdiscute.echoes.perk.totem.TotemPerk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.utils.SyncedSavedDataEntity;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class TotemEntity extends Entity implements SyncedSavedDataEntity
{
    //ticks for a line to go around the area once
    private static final int AREA_LOOP_TICKS = 40;
    //max distance between particles of a line
    private static final double AREA_SPACING = 0.25;
    //particle lifetime with 1 line, divided by lines + 1
    private static final int AREA_TRAIL_TICKS = 40;

    public Player player;
    public PerkInstance perkInstance;
    public int cooldown;

    //saved
    public int age;
    public Rarity rarity = Rarity.COMMON;
    //item it was summoned from, rendered floating over the totem
    public ItemStack item = ItemStack.EMPTY;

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

            age++;
            perk.onTick(this, perkInstance);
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

    //burst on an entity the totem just affected
    public void showTrigger(ParticleOptions particle, Entity target)
    {
        if (!(level() instanceof ServerLevel sl)) return;

        sl.sendParticles(particle, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(),
                2, target.getBbWidth() / 2, target.getBbHeight() / 4, target.getBbWidth() / 2, 0);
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
        age = ValueHelper.read("age", Codec.INT, compoundTag).orElse(0);
        rarity = ValueHelper.read("rarity", Rarity.CODEC, compoundTag).orElse(Rarity.COMMON);
        item = ItemStack.parseOptional(registryAccess(), compoundTag.getCompound("item"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compoundTag)
    {
        ValueHelper.store("perk", PerkInstance.CODEC, perkInstance, compoundTag);
        ValueHelper.store("cooldown", Codec.INT, cooldown, compoundTag);
        ValueHelper.store("age", Codec.INT, age, compoundTag);
        ValueHelper.store("rarity", Rarity.CODEC, rarity, compoundTag);
        if (!item.isEmpty())
            compoundTag.put("item", item.save(registryAccess()));
    }
}
