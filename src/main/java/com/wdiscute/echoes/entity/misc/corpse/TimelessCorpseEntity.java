package com.wdiscute.echoes.entity.misc.corpse;

import com.mojang.serialization.Codec;
import com.wdiscute.echoes.SculkAura;
import com.wdiscute.echoes.registry.ECEntityDataSerializers;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.SyncedSavedDataEntity;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TimelessCorpseEntity extends Entity implements SculkAura, SyncedSavedDataEntity
{
    public static final EntityDataAccessor<MaybeStack> STACK = SynchedEntityData.defineId(TimelessCorpseEntity.class, ECEntityDataSerializers.STACK_HOLDER.get());

    public TimelessCorpseEntity(EntityType<?> type, Level level)
    {
        super(type, level);
    }

    public void setStack(ItemStack stack)
    {
        entityData.set(STACK, new MaybeStack(stack));
    }

    public ItemStack getStack()
    {
        return entityData.get(STACK).toStack();
    }

    @Override
    public boolean isPickable()
    {
        return true;
    }

    float auraSize = 5;

    //players that already took the item
    public List<UUID> lootedBy = new ArrayList<>();

    @Override
    public void tick()
    {
        //shrinks once looted
        boolean looted = entityData.get(STACK).isEmpty() || !lootedBy.isEmpty();
        if (looted && auraSize > 0)
            auraSize -= 0.5f;

        super.tick();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand)
    {
        ItemStack stack = getStack();

        //each player can take it once
        if (lootedBy.contains(player.getUUID()))
            return InteractionResult.FAIL;

        if (player.level().isClientSide())
            return stack.isEmpty() ? InteractionResult.FAIL : InteractionResult.SUCCESS;

        if (stack.isEmpty())
            return InteractionResult.FAIL;

        player.level().playSound(null, xo, yo, zOld, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.AMBIENT);

        //drop it if the inventory is full
        if (!player.addItem(stack))
            player.drop(stack, false);

        lootedBy.add(player.getUUID());
        syncSavedData();
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData)
    {
        entityData.define(STACK, MaybeStack.EMPTY);
    }

    @Override
    public boolean hurt(DamageSource source, float amount)
    {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag)
    {
        entityData.set(STACK, ValueHelper.read("item", MaybeStack.CODEC, tag).orElse(MaybeStack.EMPTY));
        auraSize = ValueHelper.read("aura_size", Codec.FLOAT, tag).orElse(5f);
        lootedBy = new ArrayList<>(ValueHelper.read("looted_by", UUIDUtil.CODEC.listOf(), tag).orElse(List.of()));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag)
    {
        ValueHelper.store("item", MaybeStack.CODEC, entityData.get(STACK), tag);
        ValueHelper.store("aura_size", Codec.FLOAT, auraSize, tag);
        ValueHelper.store("looted_by", UUIDUtil.CODEC.listOf(), lootedBy, tag);
    }

    @Override
    public float getSculkAura()
    {
        return auraSize;
    }
}
