package com.wdiscute.echoes.blocks.anvil;

import com.wdiscute.echoes.entity.npc.trader.SoulTraderEntity;
import com.wdiscute.echoes.registry.*;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.TickableBlockEntity;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.*;

public class GleemslateAnvilBlockEntity extends BlockEntity implements TickableBlockEntity
{
    public GleemslateAnvilBlockEntity(BlockPos worldPosition, BlockState blockState)
    {
        super(ECBlockEntities.GLEEMSLATE_ANVIL.get(), worldPosition, blockState);
    }

    //last tab opened, client only
    public static boolean temperTab = false;

    //forging animation, item pops out when the ticks run out
    public int forgeTicks = 0;
    public ItemStack forging = ItemStack.EMPTY;
    public UUID forgingPlayer = null;
    public boolean tempering = false;

    //materials on the anvil and strikes so far
    public final List<ItemStack> onAnvil = new ArrayList<>();
    public int strikes = 0;

    //forged item shown after the last strike
    public ItemStack revealed = ItemStack.EMPTY;

    //trader spawned by the forge, not saved
    public UUID traderUUID = null;

    @Override
    public void tickServer(ServerLevel level, BlockPos pos, BlockState state)
    {
        //respawn the trader if it's gone
        if (level.getGameTime() % 20 == 0 && getTrader(level) == null)
            spawnTrader(level, pos, state);

        if (forgeTicks <= 0) return;

        forgeTicks--;
        setChanged();

        //tempered weapon sparkles while on the anvil
        if (tempering && forgeTicks % 4 == 0)
            level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 1, 0.2, 0.05, 0.2, 0.02);

        //hammer strikes
        if (forgeTicks == 48 || forgeTicks == 32 || forgeTicks == 16)
        {
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5f, 1.2f + level.random.nextFloat() * 0.3f);
            level.sendParticles(ECParticles.FORGE_SPARK.get(), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 12, 0.1, 0.05, 0.1, 1);

            //last strike swaps the materials for the item
            strikes++;
            if (forgeTicks == 16)
            {
                onAnvil.clear();
                revealed = forging.copy();
            }

            level.sendBlockUpdated(pos, state, state, 3);
        }

        //pops the item out for the forging player
        if (forgeTicks == 0)
        {
            ItemEntity itemEntity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, forging, 0, 0.3, 0);
            itemEntity.setTarget(forgingPlayer);
            itemEntity.setPickUpDelay(10);
            level.addFreshEntity(itemEntity);

            level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1, 1);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1, 1.5f);
            level.sendParticles(ECParticles.FORGE_SPARK.get(), pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 30, 0.1, 0.1, 0.1, 1);

            //sparkle burst and a cheer for a tempered weapon
            if (tempering)
            {
                level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 25, 0.1, 0.1, 0.1, 0.12);
                celebrate();
            }

            tempering = false;
            forging = ItemStack.EMPTY;
            forgingPlayer = null;
            revealed = ItemStack.EMPTY;
            level.sendBlockUpdated(pos, state, state, 3);
        }
    }

    public void startForging(ServerPlayer player, ItemStack stack, List<MaybeStack> cost)
    {
        strikes = 0;
        onAnvil.clear();
        for (MaybeStack material : cost)
            onAnvil.add(material.toStack().copyWithCount(1));

        if (level != null)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);

        forging = stack;
        forgingPlayer = player.getUUID();
        forgeTicks = 70;
        setChanged();

        if (level instanceof ServerLevel sl && getTrader(sl) instanceof SoulTraderEntity trader)
            sl.broadcastEntityEvent(trader, SoulTraderEntity.FORGE_EVENT);
    }

    //weapon shown on the anvil from the start
    public void startTempering(ServerPlayer player, ItemStack stack)
    {
        strikes = 0;
        onAnvil.clear();
        revealed = stack.copy();
        tempering = true;

        if (level != null)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);

        forging = stack;
        forgingPlayer = player.getUUID();
        forgeTicks = 70;
        setChanged();

        if (level instanceof ServerLevel sl && getTrader(sl) instanceof SoulTraderEntity trader)
            sl.broadcastEntityEvent(trader, SoulTraderEntity.FORGE_EVENT);
    }

    //random tap animation
    public void tap()
    {
        if (level instanceof ServerLevel sl && getTrader(sl) instanceof SoulTraderEntity trader)
            sl.broadcastEntityEvent(trader, (byte) (SoulTraderEntity.TAP_EVENT + level.random.nextInt(3)));
    }

    //cheer animation
    public void celebrate()
    {
        if (level instanceof ServerLevel sl && getTrader(sl) instanceof SoulTraderEntity trader)
            sl.broadcastEntityEvent(trader, SoulTraderEntity.CHEER_EVENT);
    }

    public void removeTrader(ServerLevel level)
    {
        SoulTraderEntity trader = getTrader(level);
        if (trader != null)
            trader.discard();
    }

    private @Nullable SoulTraderEntity getTrader(ServerLevel level)
    {
        if (traderUUID == null) return null;
        if (level.getEntity(traderUUID) instanceof SoulTraderEntity trader && trader.isAlive()) return trader;
        return null;
    }

    private void spawnTrader(ServerLevel level, BlockPos pos, BlockState state)
    {
        SoulTraderEntity trader = ECEntities.SOUL_TRADER.get().create(level);
        if (trader == null) return;

        //behind the anvil, facing its front
        Direction facing = state.getValue(GleemslateAnvilBlock.FACING);
        BlockPos behind = pos.relative(facing.getOpposite());
        trader.moveTo(behind.getX() + 0.5, behind.getY(), behind.getZ() + 0.5, facing.toYRot(), 0);
        trader.setYBodyRot(facing.toYRot());
        trader.setYHeadRot(facing.toYRot());

        level.addFreshEntity(trader);
        traderUUID = trader.getUUID();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);

        tag.putInt("forge_ticks", forgeTicks);
        tag.putBoolean("tempering", tempering);
        tag.put("forging", forging.saveOptional(registries));
        if (forgingPlayer != null)
            ValueHelper.store("forging_player", UUIDUtil.CODEC, forgingPlayer, tag);

        ListTag anvilTag = new ListTag();
        for (ItemStack material : onAnvil)
            if (!material.isEmpty())
                anvilTag.add(material.save(registries));
        tag.put("on_anvil", anvilTag);
        tag.putInt("strikes", strikes);
        tag.put("revealed", revealed.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);

        forgeTicks = tag.getInt("forge_ticks");
        tempering = tag.getBoolean("tempering");
        forging = ItemStack.parseOptional(registries, tag.getCompound("forging"));
        forgingPlayer = ValueHelper.read("forging_player", UUIDUtil.CODEC, tag).orElse(null);

        onAnvil.clear();
        for (Tag material : tag.getList("on_anvil", Tag.TAG_COMPOUND))
            onAnvil.add(ItemStack.parseOptional(registries, (CompoundTag) material));
        revealed = ItemStack.parseOptional(registries, tag.getCompound("revealed"));
        strikes = tag.getInt("strikes");
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket()
    {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries)
    {
        return saveWithoutMetadata(registries);
    }
}
