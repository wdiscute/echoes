package com.wdiscute.echoes.blocks.crystal;

import com.wdiscute.echoes.registry.ECBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class ResonanceCrystalBlock extends Block implements EntityBlock
{
    public static final IntegerProperty CHANNEL = IntegerProperty.create("channel", 0, 15);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public ResonanceCrystalBlock(Properties properties)
    {
        super(properties
                .strength(1.5F, 6.0F)
                .sound(SoundType.AMETHYST)
                .noOcclusion()
                .lightLevel(o -> o.getValue(LIT) ? 15 : 7));

        registerDefaultState(stateDefinition.any().setValue(CHANNEL, 0).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        super.createBlockStateDefinition(builder);
        builder.add(CHANNEL);
        builder.add(LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return Block.box(4, 2, 4, 12, 14, 12);
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player)
    {
        if (!(level instanceof ServerLevel sl)) return;

        if (level.getBlockEntity(pos) instanceof ResonanceCrystalBlockEntity be)
            be.hit(sl);
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile)
    {
        if (!(level instanceof ServerLevel sl)) return;

        if (level.getBlockEntity(hit.getBlockPos()) instanceof ResonanceCrystalBlockEntity be)
            be.hit(sl);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult)
    {
        if (!player.hasInfiniteMaterials()) return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof ResonanceCrystalBlockEntity be)) return InteractionResult.PASS;

        if (!level.isClientSide)
        {
            //sneak cycles how long it stays lit, 1 to 30 seconds
            if (player.isShiftKeyDown())
            {
                be.duration = be.duration >= 600 ? 20 : be.duration + 20;
                be.setChanged();
                player.displayClientMessage(Component.translatable("echoes.resonance_crystal.duration", be.duration / 20), true);
            }
            //cycles channel
            else
            {
                int channel = (state.getValue(CHANNEL) + 1) % 16;
                level.setBlock(pos, state.setValue(CHANNEL, channel), Block.UPDATE_ALL);
                player.displayClientMessage(Component.translatable("echoes.resonance_crystal.channel", channel), true);
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state)
    {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return ECBlockEntities.RESONANCE_CRYSTAL.get().create(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        if (type != ECBlockEntities.RESONANCE_CRYSTAL.get())
            return null;

        if (level.isClientSide)
            return null;

        return (l, p, s, be) -> ResonanceCrystalBlockEntity.serverTick((ServerLevel) l, p, s, (ResonanceCrystalBlockEntity) be);
    }
}
