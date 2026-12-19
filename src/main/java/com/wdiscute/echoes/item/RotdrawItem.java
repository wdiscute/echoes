package com.wdiscute.echoes.item;

import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.entity.misc.rotdrawbolt.RotdrawBoltEntity;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.souls.SoulReceive;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class RotdrawItem extends Item
{
    public static final float MAX_SOULS = 10;

    public RotdrawItem(Properties properties)
    {
        super(properties.stacksTo(1));
    }

    public static float getSouls(ItemStack stack)
    {
        return stack.getOrDefault(ECDataComponents.BOLT_SOULS, 0f);
    }

    //takes souls until the bolt is full
    public static void fill(ItemStack stack, SoulReceive receive)
    {
        float souls = getSouls(stack);
        if (souls >= MAX_SOULS) return;

        stack.set(ECDataComponents.BOLT_SOULS, souls + receive.claim(MAX_SOULS - souls));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack stack = player.getItemInHand(hand);

        if (getSouls(stack) < MAX_SOULS)
            return InteractionResultHolder.fail(stack);

        if (!level.isClientSide())
        {
            //damage comes from the perks on the bow and armor when it hits
            EchoDamage damage = new EchoDamage(player, null, stack.copy()).bypassInvulnerabilityFrames();

            level.addFreshEntity(new RotdrawBoltEntity(level, player, damage));
            stack.set(ECDataComponents.BOLT_SOULS, 0f);

            player.getCooldowns().addCooldown(this, 10);

            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1, 0.7F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1, 1.4F);
        }

        //no arm swing
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged)
    {
        //no bob when the bolt fills
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }
}
