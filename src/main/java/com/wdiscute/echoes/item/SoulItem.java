package com.wdiscute.echoes.item;

import com.wdiscute.echoes.souls.SoulsAPI;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SoulItem extends Item
{
    public SoulItem(Properties properties)
    {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context)
    {
        if (!(context.getLevel() instanceof ServerLevel sl)) return InteractionResult.SUCCESS;

        //above the clicked block
        SoulsAPI.spawnSouls(sl, Vec3.atBottomCenterOf(context.getClickedPos().above()).add(0, 0.5, 0), 1);
        if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild)
            context.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl)) return InteractionResultHolder.success(stack);

        //on top of the player
        SoulsAPI.spawnSouls(sl, player.position().add(0, player.getBbHeight() + 0.5, 0), 1);
        if (!player.getAbilities().instabuild)
            stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }
}
