package com.wdiscute.echoes.perk;

import com.wdiscute.libtooltips.Tooltips;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

//keyword a perk links to, the display explains every tag of the item once
public record PerkTag(String id)
{
    public String translationKey()
    {
        return "echoes.perk_tag." + id;
    }

    public MutableComponent name()
    {
        return Tooltips.resolveTagsToComponentFromTranslationKey(translationKey());
    }

    public MutableComponent description()
    {
        return Component.translatable(translationKey() + ".description");
    }
}
