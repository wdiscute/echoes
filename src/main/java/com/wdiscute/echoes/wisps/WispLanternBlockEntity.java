package com.wdiscute.echoes.wisps;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.builder.BuilderLevel;
import com.wdiscute.echoes.builder.BuilderManager;
import com.wdiscute.echoes.network.ECCBWispFreedPayload;
import com.wdiscute.echoes.registry.ECBlockEntities;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class WispLanternBlockEntity extends BlockEntity
{
    public @Nullable ResourceLocation wisp = null;

    //client game time of when the wisps left to fly around a player
    public long freedAt = 0;

    public WispLanternBlockEntity(BlockPos pos, BlockState state)
    {
        super(ECBlockEntities.WISP_LANTERN.get(), pos, state);
    }

    //next free id of the builder level it was placed in, copied lanterns keep theirs if it's not used
    public void setDefaultWisp(ServerLevel sl)
    {
        if (!sl.dimension().equals(Echoes.BUILDER)) return;

        BuilderLevel builderLevel = BuilderManager.get(sl.getServer()).getAt(worldPosition);
        if (builderLevel == null) return;

        List<ResourceLocation> used = new ArrayList<>();
        for (WispLanternBlockEntity be : builderLevel.getWispLanterns(sl))
            if (be != this && be.wisp != null)
                used.add(be.wisp);

        if (wisp != null && !used.contains(wisp)) return;

        int number = 1;
        while (used.contains(Echoes.rl(builderLevel.getSlug() + "/" + number)))
            number++;

        setWisp(sl, Echoes.rl(builderLevel.getSlug() + "/" + number));
    }

    public void setWisp(ServerLevel sl, ResourceLocation wisp)
    {
        this.wisp = wisp;
        setChanged();
        sl.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    //changes the id from the screen, the same lantern on the other side of a builder level too
    public void rename(ServerLevel sl, ResourceLocation wisp)
    {
        if (sl.dimension().equals(Echoes.BUILDER)
            && sl.getBlockEntity(BuilderLevel.getTwin(worldPosition)) instanceof WispLanternBlockEntity twin
            && twin.wisp != null
            && twin.wisp.equals(this.wisp))
            twin.setWisp(sl, wisp);

        setWisp(sl, wisp);
    }

    public void free(ServerPlayer player)
    {
        if (wisp == null) return;
        if (WispAPI.has(player, wisp)) return;

        ServerLevel sl = player.serverLevel();

        //wisps fly around the player and back, sent before the wisp is added
        PacketDistributor.sendToPlayersNear(sl, null, player.getX(), player.getY(), player.getZ(), 64,
                new ECCBWispFreedPayload(worldPosition, player.getId()));

        WispAPI.add(player, wisp);

        sl.playSound(null, worldPosition, SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.BLOCKS, 1.0F, 1.2F);
        sl.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.4F);

        player.displayClientMessage(Component.translatable("echoes.wisp.freed", WispAPI.getCount(player)), true);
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

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        if (wisp != null)
            ValueHelper.store("wisp", ResourceLocation.CODEC, wisp, tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        wisp = ValueHelper.read("wisp", ResourceLocation.CODEC, tag).orElse(null);
    }
}
