package com.wdiscute.echoes.mixin;

import com.wdiscute.echoes.Rarity;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.libtooltips.Tooltips;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public class GetNameMixin
{
    @Inject(method = "getHoverName", at = @At("HEAD"), cancellable = true)
    public void getHoverNameMixin(CallbackInfoReturnable<Component> cir)
    {
        ItemStack stack = (ItemStack) (Object) this;

        if (stack.has(ECDataComponents.RARITY))
        {
            Component baseName = stack.getItem().getName(stack);
            if (stack.has(DataComponents.CUSTOM_NAME))
                baseName = stack.get(DataComponents.CUSTOM_NAME);

            Rarity rarity = stack.getOrDefault(ECDataComponents.RARITY, Rarity.COMMON);

            //decode name string and return value
            MutableComponent returnValue = Tooltips.resolveTagsToComponent(rarity.wrapWithRarityMarkdownAsString(baseName.getString()));
            cir.setReturnValue(returnValue);
        }
    }
}
