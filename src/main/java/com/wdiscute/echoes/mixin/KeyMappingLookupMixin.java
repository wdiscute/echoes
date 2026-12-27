package com.wdiscute.echoes.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.wdiscute.echoes.builder.client.BuilderClient;
import com.wdiscute.echoes.registry.ECKeyMappings;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyMappingLookup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = KeyMappingLookup.class, remap = false)
public abstract class KeyMappingLookupMixin
{
    //level builder keys are the only ones pressed while building
    @Inject(method = "getAll(Lcom/mojang/blaze3d/platform/InputConstants$Key;Z)Ljava/util/List;", at = @At("RETURN"), cancellable = true)
    private void echoes$getAll(InputConstants.Key keyCode, boolean releasing, CallbackInfoReturnable<List<KeyMapping>> cir)
    {
        if (releasing) return;
        if (!BuilderClient.isInBuilder()) return;

        for (KeyMapping key : List.of(ECKeyMappings.BUILDER_MENU, ECKeyMappings.BUILDER_SWITCH_SIDE))
            if (cir.getReturnValue().contains(key))
            {
                cir.setReturnValue(List.of(key));
                return;
            }
    }
}
