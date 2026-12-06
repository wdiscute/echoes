package com.wdiscute.echoes.item;

import com.wdiscute.echoes.entity.misc.totem.TotemEntity;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECEntities;
import com.wdiscute.echoes.timeless.TimelessData;
import com.wdiscute.echoes.perk.PerkInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
        ItemStack stack = player.getItemInHand(usedHand);

        //souls and entities are server side only
        if (level.isClientSide())
            return super.use(level, player, usedHand);

        List<PerkInstance> perks = stack.getOrDefault(ECDataComponents.PERKS, List.of());

        for (PerkInstance instance : perks)
        {
            //if player has enough souls to summon the totem, value is the summon cost
            if (TimelessData.consumeSouls(player, instance.getValue()))
            {
                TotemEntity totemEntity = ECEntities.TOTEM.get().create(level);

                if (totemEntity != null)
                {
                    totemEntity.setPerk(instance);
                    totemEntity.player = player;
                    //lines around the area depend on the totem's rarity
                    var tradeInfo = stack.get(ECDataComponents.TRADE_INFO);
                    if (tradeInfo != null)
                        totemEntity.rarity = tradeInfo.first();
                    totemEntity.item = stack.copyWithCount(1);
                    totemEntity.setPos(player.position());
                    level.addFreshEntity(totemEntity);
                }
            }
            else
            {
                player.displayClientMessage(Component.literal("Not enough souls to summon the totem..."), true);
            }
        }

        return super.use(level, player, usedHand);
    }
}
