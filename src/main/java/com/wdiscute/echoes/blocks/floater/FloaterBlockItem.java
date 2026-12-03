package com.wdiscute.echoes.blocks.floater;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class FloaterBlockItem extends BlockItem
{
    public FloaterBlockItem(Block block, Properties properties)
    {
        super(block, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack stack = player.getItemInHand(hand);

        //place in the air a few blocks in front of where the player is looking
        Vec3 target = player.getEyePosition().add(player.getLookAngle().scale(4));
        BlockPos pos = BlockPos.containing(target);
        BlockHitResult hitResult = new BlockHitResult(target, Direction.UP, pos, false);

        //goes through BlockItem#place so the stack's components get applied to the block entity
        if (place(new BlockPlaceContext(level, player, hand, stack, hitResult)).consumesAction())
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);

        return InteractionResultHolder.pass(stack);
    }
}
