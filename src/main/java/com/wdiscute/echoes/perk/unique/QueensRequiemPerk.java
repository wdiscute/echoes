package com.wdiscute.echoes.perk.unique;

import com.wdiscute.echoes.registry.ECKeywords;
import com.wdiscute.echoes.perk.Keyword;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.Lacerate;
import com.wdiscute.echoes.damage.LacerateConsume;
import com.wdiscute.echoes.entity.misc.requiembolt.RequiemBoltEntity;
import com.wdiscute.echoes.item.QueensRequiemItem;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECStats;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class QueensRequiemPerk extends Perk
{
    //cooldown is the ticks to refill a charge
    public static final String CHARGES = "charges";

    @Override
    public void onHit(@NotNull EchoDamage damage, PerkInstance instance)
    {
        //only its own bolts lacerate
        if (damage.directEntity instanceof RequiemBoltEntity)
        {
            Lacerate.addStacks(damage.target, 1);

            if (damage.getPlayer() != null)
                damage.getPlayer().awardStat(ECStats.LACERATE_STACKS_APPLIED.get());
        }
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.COOLDOWN, CHARGES);
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance instance)
    {
        return Component.translatable("echoes.perk.queens_requiem.title");
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        return List.of(
                line("echoes.perk.queens_requiem.description.1"),
                line("echoes.perk.queens_requiem.description.2")
        );
    }

    @Override
    public List<Keyword> getKeywords(ItemStack stack, PerkInstance instance)
    {
        return List.of(ECKeywords.LACERATE);
    }
}
