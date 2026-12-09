package com.wdiscute.echoes.damage;

import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class Lacerate
{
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
            //needles thrown out of the mob's center
            sl.sendParticles(ECParticles.LACERATE_NEEDLE.get(), entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(),
                    10 + stacks * 3, 0.1, 0.1, 0.1, 1);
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

        explode(entity, killer, stacks);
    }

    //damages everything around the entity, source may be null when no player caused it
    public static void explode(LivingEntity entity, @Nullable Player source, int stacks)
    {
        burstEffects(entity, stacks);

        //explosion doesn't trigger perks or knock back, it can kill and chain into other lacerated entities
        List<LivingEntity> targets = entity.level().getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(10),
                o -> o != entity && o.isAlive() && !(o instanceof Player) && o.distanceTo(entity) < 10);

        for (LivingEntity target : targets)
        {
            //full damage up close, down to nothing at 10 blocks
            float falloff = 1 - target.distanceTo(entity) / 10;

            new EchoDamage(source, null, ItemStack.EMPTY)
                    .add(ECDamageTypes.LACERATE, 4 * stacks * falloff)
                    .noPerks()
                    .noKnockback()
                    .bypassInvulnerabilityFrames()
                    .apply(target);
        }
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
