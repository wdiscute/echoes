package com.wdiscute.echoes.blocks;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GleemslateWallBlock extends WallBlock
{
    public static final BooleanProperty UPDATABLE = BooleanProperty.create("updatable");

    public GleemslateWallBlock(Properties properties)
    {
        super(properties
                .requiresCorrectToolForDrops()
                .strength(1.5F, 6.0F)
                .sound(SoundType.AMETHYST)
        );
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return super.getShape(state.setValue(UPDATABLE, true), level, pos, context);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return super.getCollisionShape(state.setValue(UPDATABLE, true), level, pos, context);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction facing, BlockState facingState, LevelAccessor level, BlockPos currentPos, BlockPos facingPos)
    {
        if (state.getValue(UPDATABLE))
            return super.updateShape(state, facing, facingState, level, currentPos, facingPos);
        return state;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        super.createBlockStateDefinition(builder);
        builder.add(UPDATABLE);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player)
    {
        ItemStack stack = super.getCloneItemStack(state, target, level, pos, player);
        if (!level.isClientSide()) return stack;
        if (!player.isCreative()) return stack;
        if (!Screen.hasControlDown()) return stack;

        //store connections on the item
        stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY
                .with(UPDATABLE, false)
                .with(UP, state)
                .with(NORTH_WALL, state)
                .with(SOUTH_WALL, state)
                .with(EAST_WALL, state)
                .with(WEST_WALL, state));
        return stack;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult)
    {
        if (player.isCreative())
        {
            state = state.setValue(UPDATABLE, false);

            switch (hitResult.getDirection())
            {
                case NORTH -> state = state.setValue(NORTH_WALL, WallSide.TALL);
                case SOUTH -> state = state.setValue(SOUTH_WALL, WallSide.TALL);
                case EAST -> state = state.setValue(EAST_WALL, WallSide.TALL);
                case WEST -> state = state.setValue(WEST_WALL, WallSide.TALL);
                default ->
                {
                    return InteractionResult.PASS;
                }
            }

            level.setBlockAndUpdate(pos, state);
        }
        return super.useWithoutItem(state, level, pos, player, hitResult);
    }
}
