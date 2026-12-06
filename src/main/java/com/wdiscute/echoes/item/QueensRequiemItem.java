package com.wdiscute.echoes.item;

import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.entity.misc.requiembolt.RequiemBoltEntity;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.perk.unique.QueensRequiemPerk;
import com.wdiscute.echoes.registry.ECDataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

public class QueensRequiemItem extends Item
{
    public static final int SHOT_COOLDOWN = 5;
    private static final int DEFAULT_CHARGES = 4;
    private static final int DEFAULT_RECHARGE_TICKS = 200;

    public QueensRequiemItem(Properties properties)
    {
        super(properties.stacksTo(1));
    }

    public static Optional<PerkInstance> getPerk(ItemStack stack)
    {
        return stack.getOrDefault(ECDataComponents.PERKS, List.<PerkInstance>of()).stream()
                .filter(o -> o.perk() instanceof QueensRequiemPerk)
                .findFirst();
    }

    public static int getMaxCharges(ItemStack stack)
    {
        return getPerk(stack).map(o -> (int) o.get(QueensRequiemPerk.CHARGES)).filter(o -> o > 0).orElse(DEFAULT_CHARGES);
    }

    public static int getRechargeTicks(ItemStack stack)
    {
        return getPerk(stack).map(o -> (int) o.getCooldown()).filter(o -> o > 0).orElse(DEFAULT_RECHARGE_TICKS);
    }

    //new bows start full
    public static int getCharges(ItemStack stack)
    {
        return stack.getOrDefault(ECDataComponents.CHARGES, getMaxCharges(stack));
    }

    //0 to 1, how far the next charge is, 0 when full, time can include the partial tick for smooth rendering
    public static float getRechargeProgress(ItemStack stack, double gameTime)
    {
        Long start = stack.get(ECDataComponents.RECHARGE_START);
        if (start == null || getCharges(stack) >= getMaxCharges(stack)) return 0;
        return (float) Math.clamp((gameTime - start) / getRechargeTicks(stack), 0, 1);
    }

    //returned charges fill the empty slots, the refilling one keeps its progress
    public static void refund(ItemStack stack, int amount)
    {
        if (amount <= 0) return;

        int max = getMaxCharges(stack);
        int charges = Math.min(max, getCharges(stack) + amount);
        stack.set(ECDataComponents.CHARGES, charges);

        if (charges >= max)
            stack.remove(ECDataComponents.RECHARGE_START);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack stack = player.getItemInHand(hand);
        int charges = getCharges(stack);

        if (charges <= 0)
            return InteractionResultHolder.fail(stack);

        if (!level.isClientSide())
        {
            Optional<PerkInstance> perk = getPerk(stack);

            //prisma damage from the perk, perks on the bow and armor are added when it hits
            EchoDamage damage = new EchoDamage(player, null, stack.copy()).bypassInvulnerabilityFrames();
            perk.ifPresent(o -> damage.add(o.perk().getDamageType(stack, o), o.getDamage()));

            level.addFreshEntity(new RequiemBoltEntity(level, player, damage));

            //refill timer starts when the first charge is spent
            if (charges >= getMaxCharges(stack))
                stack.set(ECDataComponents.RECHARGE_START, level.getGameTime());
            stack.set(ECDataComponents.CHARGES, charges - 1);

            player.getCooldowns().addCooldown(this, SHOT_COOLDOWN);

            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1, 1.2F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.8F);
        }

        //consume instead of success so the arm doesn't swing
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected)
    {
        if (level.isClientSide()) return;

        int max = getMaxCharges(stack);
        int charges = getCharges(stack);

        if (charges >= max)
        {
            if (stack.has(ECDataComponents.RECHARGE_START))
                stack.remove(ECDataComponents.RECHARGE_START);
            return;
        }

        long now = level.getGameTime();
        Long start = stack.get(ECDataComponents.RECHARGE_START);
        if (start == null)
        {
            stack.set(ECDataComponents.RECHARGE_START, now);
            return;
        }

        //only touch the components when a charge is actually done
        int recharge = getRechargeTicks(stack);
        if (now - start < recharge) return;

        while (charges < max && now - start >= recharge)
        {
            charges++;
            start += recharge;
        }

        stack.set(ECDataComponents.CHARGES, charges);
        if (charges >= max)
            stack.remove(ECDataComponents.RECHARGE_START);
        else
            stack.set(ECDataComponents.RECHARGE_START, start);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged)
    {
        //charges changing shouldn't bob the bow
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }
}
