package com.wdiscute.echoes.mixin;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.builder.BuilderManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin
{
    @Shadow
    @Final
    Level level;

    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void echoes$setBlockState(BlockPos pos, BlockState state, boolean isMoving, CallbackInfoReturnable<BlockState> cir)
    {
        if (cir.getReturnValue() == null) return;

        if (level instanceof ServerLevel sl && sl.dimension().equals(Echoes.BUILDER))
            BuilderManager.onBlockChanged(sl, pos, cir.getReturnValue(), state);
    }
}
