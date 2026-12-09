package com.wdiscute.echoes.mixin;

import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(AdvancementWidget.class)
public class AdvancementWidgetMixin
{
    //max title width 163 -> 300
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 163))
    private int increaseTitleMaxWidth(int original)
    {
        return 300;
    }
}
