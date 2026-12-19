package com.wdiscute.echoes.perk.unique;

import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.Fester;
import com.wdiscute.echoes.entity.misc.rotdrawbolt.RotdrawBoltEntity;
import com.wdiscute.echoes.perk.Keyword;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECKeywords;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class RotdrawPerk extends Perk
{
    @Override
    public void onHit(@NotNull EchoDamage damage, PerkInstance instance)
    {
        //only its own bolts fester
        if (damage.directEntity instanceof RotdrawBoltEntity && damage.getPlayer() != null)
            Fester.apply(damage.target, damage.getPlayer(), damage.weapon, (int) instance.get(Perk.DURATION), 0);
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.DURATION);
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance instance)
    {
        return Component.translatable("echoes.perk.rotdraw.title");
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        return List.of(
                line("echoes.perk.rotdraw.description.1"),
                line("echoes.perk.rotdraw.description.2", seconds(instance, Perk.DURATION))
        );
    }

    @Override
    public List<Keyword> getKeywords(ItemStack stack, PerkInstance instance)
    {
        return List.of(ECKeywords.FESTER, ECKeywords.SOULS);
    }
}
