package com.wdiscute.echoes.wisps;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.EchoesClient;
import com.wdiscute.echoes.registry.ECBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class WispLanternBlock extends LanternBlock implements EntityBlock
{
    public WispLanternBlock(Properties properties)
    {
        super(properties
                .mapColor(MapColor.GOLD)
                .forceSolidOn()
                .strength(-1.0F, 3600000.0F)
                .noLootTable()
                .sound(SoundType.LANTERN)
                .lightLevel(o -> 10)
                .noOcclusion()
                .pushReaction(PushReaction.BLOCK));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack)
    {
        super.setPlacedBy(level, pos, state, placer, stack);

        if (level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof WispLanternBlockEntity be)
            be.setDefaultWisp(sl);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult)
    {
        if (!(level.getBlockEntity(pos) instanceof WispLanternBlockEntity be)) return InteractionResult.PASS;

        //free the wisp
        if (level.dimension().equals(Echoes.TIMELESS))
        {
            if (be.wisp == null) return InteractionResult.PASS;
            if (WispAPI.has(player, be.wisp)) return InteractionResult.PASS;

            if (level.isClientSide)
                EchoesClient.openWispScreen(be);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        //change its id
        if (!player.hasInfiniteMaterials()) return InteractionResult.PASS;

        if (level.isClientSide)
            EchoesClient.openWispIdScreen(be);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return ECBlockEntities.WISP_LANTERN.get().create(pos, state);
    }
}
