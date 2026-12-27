package com.wdiscute.echoes.blocks.marker;

import com.mojang.serialization.MapCodec;
import com.wdiscute.echoes.registry.ECBlockEntities;
import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.utils.StringRepresentableAutoForEnums;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;


public class TimelessMarkerBlock extends HorizontalDirectionalBlock implements EntityBlock
{
    public static final EnumProperty<Type> TYPE = EnumProperty.create("type", Type.class);

    public TimelessMarkerBlock(Properties properties)
    {
        super(properties.strength(1.5F, 6.0F));
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player)
    {
        return makeStack(state.getValue(TYPE));
    }

    //marker item that places the given type
    public static ItemStack makeStack(Type type)
    {
        ItemStack stack = new ItemStack(ECBlocks.TIMELESS_MARKER.get());
        stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(TYPE, type));
        stack.set(DataComponents.ITEM_NAME, Component.translatable("echoes.timeless_marker.named", type.getName()));
        return stack;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec()
    {
        return null;
    }

    public enum Type implements StringRepresentableAutoForEnums
    {
        SPAWN_POINT,
        TIMELESS_CORPSE,
        HEART,
        LANTERN,
        GROUND_MELEE_ENEMY,
        GROUND_RANGED_ENEMY,
        FLYING_ENEMY,
        BLACKSMITH_UPGRADER,
        PORTAL,
        CHEST,
        ANOMALY,
        BOSS,
        DUMMY;

        public Component getName()
        {
            return Component.translatable("echoes.timeless_marker." + getSerializedName());
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        return this.defaultBlockState().setValue(TYPE, Type.SPAWN_POINT).setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        super.createBlockStateDefinition(builder);
        builder.add(TYPE);
        builder.add(FACING);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult)
    {
        if (!level.isClientSide && player instanceof ServerPlayer sp)
            sp.openMenu(new SimpleMenuProvider((id, inv, o) -> new TimelessMarkerMenu(id, pos), Component.literal("Timeless Marker")), pos);

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state)
    {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState)
    {
        return ECBlockEntities.TIMELESS_MARKER.get().create(worldPosition, blockState);
    }
}
