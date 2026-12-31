package com.wdiscute.echoes.blocks;

import com.wdiscute.echoes.registry.ECBlockEntities;
import com.wdiscute.utils.StringRepresentableAutoForEnums;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class PrismaPaneBlock extends Block implements EntityBlock
{
    public PrismaPaneBlock(Properties properties)
    {
        super(properties
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .sound(SoundType.AMETHYST)
                .strength(1.5F, 6.0F)
                .lightLevel(bs -> 15));
    }

    public static final EnumProperty<Facing> FACING = EnumProperty.create("facing", Facing.class);

    public enum Facing implements StringRepresentableAutoForEnums
    {
        NORTH,
        NORTHEAST,
        EAST,
        SOUTHEAST,
        SOUTH,
        SOUTHWEST,
        WEST,
        NORTHWEST,
        ;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    private static final VoxelShape NORTH_SOUTH_SHAPE =
            Block.box(0, 0, 5, 16, 16, 11);

    private static final VoxelShape EAST_WEST_SHAPE =
            Block.box(5, 0, 0, 11, 16, 16);

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return switch (state.getOptionalValue(FACING).orElse(Facing.NORTH))
        {
            case NORTH, SOUTH -> NORTH_SOUTH_SHAPE;
            case EAST, WEST -> EAST_WEST_SHAPE;
            default -> NORTH_SOUTH_SHAPE;
        };
    }

    private static boolean isEastWest(BlockState state)
    {
        Facing facing = state.getValue(FACING);
        return facing == Facing.EAST || facing == Facing.WEST;
    }

    //hides the sides between connected panes
    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacentState, Direction direction)
    {
        if (!adjacentState.is(this)) return false;
        return isEastWest(state) == isEastWest(adjacentState);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        Facing facing = switch (context.getHorizontalDirection())
        {
            case NORTH -> Facing.NORTH;
            case SOUTH -> Facing.SOUTH;
            case WEST -> Facing.WEST;
            case EAST -> Facing.EAST;
            default -> Facing.NORTH;
        };

        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public RenderShape getRenderShape(BlockState state)
    {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState)
    {
        return ECBlockEntities.PRISMA_PANE.get().create(worldPosition, blockState);
    }
}
