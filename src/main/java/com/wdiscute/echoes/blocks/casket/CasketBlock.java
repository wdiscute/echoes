package com.wdiscute.echoes.blocks.casket;

import com.wdiscute.echoes.ECConfig;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECBlockEntities;
import com.wdiscute.echoes.registry.ECItems;
import com.wdiscute.echoes.timeless.SoulsApi;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.TimelessLootEntry;
import com.wdiscute.echoes.timeless.TimelessManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CasketBlock extends Block implements EntityBlock
{
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public CasketBlock(Properties properties)
    {
        super(properties.noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    protected static final VoxelShape SHAPE = Block.box(3.0F, 3.0F, 3.0F, 13.0F, 13.0F, 13.0F);

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return SHAPE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state)
    {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new CasketBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        if (type != ECBlockEntities.CASKET.get())
            return null;

        //client only spawns particles, the halves animate off openedAt in the renderer
        if (level.isClientSide)
            return (l, p, s, be) -> CasketBlockEntity.clientTick(l, p, s, (CasketBlockEntity) be);

        return (l, p, s, be) -> CasketBlockEntity.serverTick(l, p, s, (CasketBlockEntity) be);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult)
    {
        if (!(level.getBlockEntity(pos) instanceof CasketBlockEntity casket))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        //already opening
        if (casket.openedAt >= 0)
            return ItemInteractionResult.CONSUME;

        if (level instanceof ServerLevel sl)
        {
            level.playSound(null, pos.getX(), pos.getY(), pos.getZ(), SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.6F, 0.5F);
            level.playSound(null, pos.getX(), pos.getY(), pos.getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS);

            List<PerkInstance> activePerks = Perk.getActivePerks(player, player.getMainHandItem());

            TimelessInstance closest = TimelessManager.getClosest(sl.getServer(), player.blockPosition());

            float rolls = ECConfig.BASE_CHEST_ROLLS.get();

            //add extra rolls from perks
            for (PerkInstance activePerk : activePerks)
                rolls += activePerk.perk().addChestRolls(player, activePerk);

            //roll loot now, it gets dropped once the halves are open
            float baseSoulsToSpawn = 0;
            List<ItemStack> stacks = TimelessLootEntry.resolveStacks(level.getRandom(), closest, player, null, rolls, true);
            for (ItemStack stack : stacks)
            {
                if (stack.is(ECItems.SOUL))
                    baseSoulsToSpawn++;
                else
                    casket.pendingLoot.add(stack);
            }

            casket.pendingSouls = SoulsApi.calculateSouls(player, ItemStack.EMPTY, baseSoulsToSpawn);
            casket.openedAt = level.getGameTime();
            casket.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
        }
        return ItemInteractionResult.SUCCESS;
    }
}
