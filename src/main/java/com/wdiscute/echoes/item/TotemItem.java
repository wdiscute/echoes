package com.wdiscute.echoes.item;

import com.wdiscute.echoes.entity.misc.totem.TotemEntity;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECEntities;
import com.wdiscute.echoes.souls.SoulsAPI;
import com.wdiscute.echoes.perk.PerkInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

public class TotemItem extends Item
{
    public TotemItem(Properties properties)
    {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand)
    {
        player.startUsingItem(usedHand);
        return InteractionResultHolder.consume(player.getItemInHand(usedHand));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack)
    {
        return UseAnim.BOW;
    }

    //ticks the totem has to be held before it's summoned
    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity)
    {
        return 20;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity)
    {
        //souls and entities are server side only
        if (level.isClientSide() || !(entity instanceof Player player))
            return stack;

        boolean summoned = false;

        for (PerkInstance instance : stack.getOrDefault(ECDataComponents.PERKS, List.<PerkInstance>of()))
        {
            //if player has enough souls to summon the totem, value is the summon cost
            if (SoulsAPI.consumeSouls(player, instance.getValue()))
            {
                TotemEntity totemEntity = ECEntities.TOTEM.get().create(level);

                if (totemEntity != null)
                {
                    totemEntity.setPerk(instance);
                    totemEntity.player = player;
                    totemEntity.playerUUID = player.getUUID();
                    //lines around the area depend on the totem's rarity
                    var tradeInfo = stack.get(ECDataComponents.BLACKSMITH_ENTRY);
                    if (tradeInfo != null)
                        totemEntity.rarity = tradeInfo.first();
                    totemEntity.item = stack.copyWithCount(1);
                    totemEntity.setPos(player.position());
                    level.addFreshEntity(totemEntity);
                    summoned = true;
                }
            }
            else
            {
                player.displayClientMessage(Component.translatable("echoes.totem.not_enough_souls"), true);
            }
        }

        //30 seconds, only once a totem was actually summoned
        if (summoned)
            player.getCooldowns().addCooldown(this, 600);

        return stack;
    }
}
