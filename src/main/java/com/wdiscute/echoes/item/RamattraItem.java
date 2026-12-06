package com.wdiscute.echoes.item;

import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.entity.misc.unleashedsoul.UnleashedSoulEntity;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECEntities;
import com.wdiscute.echoes.registry.ECPerks;
import com.wdiscute.echoes.timeless.TimelessData;
import com.wdiscute.echoes.perk.PerkInstance;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class RamattraItem extends Item
{
    public RamattraItem(Properties properties)
    {
        super(properties.stacksTo(1));
    }

    @Override
    public int getUseDuration(ItemStack itemStack, LivingEntity user)
    {
        return Integer.MAX_VALUE;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity livingEntity)
    {
        if (livingEntity instanceof Player player)
            player.getCooldowns().addCooldown(this, 10);
        return super.finishUsingItem(stack, level, livingEntity);
    }

    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack itemStack, int ticksRemaining)
    {
        if (livingEntity instanceof ServerPlayer player && level.getGameTime() % 3 == 0 && TimelessData.consumeSouls(player, 1))
        {

            //get damage to spawn soul with
            List<PerkInstance> list = itemStack.getOrDefault(ECDataComponents.PERKS, List.<PerkInstance>of()).stream().filter(o -> o.perk().equals(ECPerks.RAMATTRA.get())).toList();

            //soul damage from the ramattra perk, built here and applied by the projectile on hit
            EchoDamage damage = new EchoDamage(player, null, itemStack.copy()).bypassInvulnerabilityFrames();
            if (list.isEmpty())
                damage.add(ECDamageTypes.SOUL, 1);
            else
                damage.add(list.getFirst().perk().getDamageType(itemStack, list.getFirst()), list.getFirst().getDamage());

            Vec3 direction = player.getLookAngle();
            UnleashedSoulEntity projectile = new UnleashedSoulEntity(
                    ECEntities.UNLEASHED_SOUL.get(),
                    player,
                    direction,
                    level,
                    20,
                    damage
            );

            level.addFreshEntity(projectile);
        }
        super.onUseTick(level, livingEntity, itemStack, ticksRemaining);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack stack = player.getItemInHand(hand);
        if (canContinueUsing(stack, stack))
        {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        else
            return InteractionResultHolder.pass(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected)
    {
        if (entity instanceof Player player)
            stack.set(ECDataComponents.RAMATTRA_CAN_USE.get(), player.hasInfiniteMaterials() || TimelessData.get(player).souls() >= 1);
        super.inventoryTick(stack, level, entity, slotId, isSelected);
    }

    @Override
    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack)
    {
        return super.canContinueUsing(oldStack, newStack) && newStack.getOrDefault(ECDataComponents.RAMATTRA_CAN_USE.get(), false);
    }
}
