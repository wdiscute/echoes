package com.wdiscute.echoes.blocks.barrier;

import com.wdiscute.echoes.blocks.PrismaPaneBlock;
import com.wdiscute.echoes.registry.ECBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

public class PrismaBarrierBlock extends PrismaPaneBlock
{
    public static final IntegerProperty CHANNEL = IntegerProperty.create("channel", 0, 15);

    public PrismaBarrierBlock(Properties properties)
    {
        super(properties
                .sound(SoundType.AMETHYST)
        );
        registerDefaultState(stateDefinition.any().setValue(FACING, Facing.NORTH).setValue(CHANNEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        super.createBlockStateDefinition(builder);
        builder.add(CHANNEL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        BlockState state = super.getStateForPlacement(context);

        //joins the channel of a touching barrier
        for (Direction dir : Direction.values())
        {
            BlockState bs = context.getLevel().getBlockState(context.getClickedPos().relative(dir));
            if (bs.is(this))
                return state.setValue(CHANNEL, bs.getValue(CHANNEL));
        }

        return state;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult)
    {
        if (!player.hasInfiniteMaterials()) return InteractionResult.PASS;

        //cycles channel for the whole connected wall
        if (!level.isClientSide)
        {
            int channel = (state.getValue(CHANNEL) + 1) % 16;
            int count = floodFill(level, pos, channel);
            player.displayClientMessage(Component.translatable("echoes.prisma_barrier.channel", channel, count), true);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    //sets the channel on every barrier connected to this one, up to 4096 blocks
    public static int floodFill(Level level, BlockPos start, int channel)
    {
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);

        while (!queue.isEmpty())
        {
            BlockPos bp = queue.poll();
            level.setBlock(bp, level.getBlockState(bp).setValue(CHANNEL, channel), Block.UPDATE_CLIENTS);

            for (Direction dir : Direction.values())
            {
                BlockPos next = bp.relative(dir);
                if (visited.size() < 4096 && level.getBlockState(next).is(ECBlocks.PRISMA_BARRIER) && visited.add(next))
                    queue.add(next);
            }
        }

        return visited.size();
    }
}
