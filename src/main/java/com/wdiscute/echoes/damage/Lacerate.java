package com.wdiscute.echoes.damage;

import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECDataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class Lacerate
{
    private static final DustParticleOptions PARTICLE = new DustParticleOptions(new Vector3f(0.75F, 0.1F, 0.15F), 0.8F);

    public static int getStacks(LivingEntity entity)
    {
        return entity.getData(ECDataAttachments.LACERATE);
    }

    public static void addStacks(LivingEntity entity, int amount)
    {
        entity.setData(ECDataAttachments.LACERATE, getStacks(entity) + amount);
    }

    //particles and sound of stacks bursting, more stacks more particles
    public static void burstEffects(LivingEntity entity, int stacks)
    {
        if (entity.level() instanceof ServerLevel sl)
        {
            sl.sendParticles(PARTICLE, entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(),
                    8 + stacks * 4, entity.getBbWidth() / 2, entity.getBbHeight() / 3, entity.getBbWidth() / 2, 0);

            //white sparks flying out of the mob's center
            sl.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(),
                    10 + stacks * 3, 0.1, 0.1, 0.1, 0.15);
        }

        entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1, 0.8F);
    }

    //explodes on the dead entity, killer may be null when it didn't die to a player
    public static void onDeath(LivingEntity entity, @Nullable Player killer)
    {
        int stacks = getStacks(entity);
        if (stacks <= 0) return;

        entity.setData(ECDataAttachments.LACERATE, 0);

        //weapons get a chance to claim the stacks
        if (killer != null)
            claim(new LacerateConsume(killer, entity, stacks));

        burstEffects(entity, stacks);

        //explosion doesn't trigger perks or knock back, it can kill and chain into other lacerated entities
        List<LivingEntity> targets = entity.level().getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(1),
                o -> o != entity && o.isAlive() && !(o instanceof Player));

        for (LivingEntity target : targets)
            new EchoDamage(killer, null, ItemStack.EMPTY)
                    .add(ECDamageTypes.LACERATE, 4 * stacks)
                    .noPerks()
                    .noKnockback()
                    .bypassInvulnerabilityFrames()
                    .apply(target);
    }

    //main hand, offhand then hotbar, every perk that reacts gets asked until nothing is left
    private static void claim(LacerateConsume consume)
    {
        Inventory inventory = consume.killer.getInventory();

        List<ItemStack> order = new ArrayList<>();
        order.add(consume.killer.getMainHandItem());
        order.add(consume.killer.getOffhandItem());
        for (int i = 0; i < Inventory.getSelectionSize(); i++)
            if (i != inventory.selected)
                order.add(inventory.getItem(i));

        for (ItemStack stack : order)
        {
            for (PerkInstance perk : stack.getOrDefault(ECDataComponents.PERKS, List.<PerkInstance>of()))
            {
                if (!perk.perk().reactsToLacerate()) continue;

                consume.weapon = stack;
                perk.perk().onLacerateConsumed(consume, perk);

                if (consume.remaining <= 0) return;
            }
        }
    }
}
