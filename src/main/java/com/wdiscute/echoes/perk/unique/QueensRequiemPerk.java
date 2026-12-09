package com.wdiscute.echoes.perk.unique;

import com.wdiscute.echoes.registry.ECKeywords;
import com.wdiscute.echoes.perk.Keyword;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.damage.Lacerate;
import com.wdiscute.echoes.damage.LacerateConsume;
import com.wdiscute.echoes.entity.misc.requiembolt.RequiemBoltEntity;
import com.wdiscute.echoes.item.QueensRequiemItem;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.registry.ECStats;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class QueensRequiemPerk extends Perk
{
    //damage is the shot damage, cooldown is the ticks to refill a charge
    public static final String CHARGES = "charges";

    @Override
    public ResourceKey<EchoDamageType> getDamageType(ItemStack weapon, PerkInstance instance)
    {
        return ECDamageTypes.PRISMA;
    }

    @Override
    public void onHit(@NotNull EchoDamage damage, PerkInstance instance)
    {
        //only its own bolts lacerate, the bolt's damage itself is built by the item
        if (damage.directEntity instanceof RequiemBoltEntity)
        {
            Lacerate.addStacks(damage.target, 1);

            if (damage.getPlayer() != null)
                damage.getPlayer().awardStat(ECStats.LACERATE_STACKS_APPLIED.get());
        }
    }

    @Override
    public boolean reactsToLacerate()
    {
        return true;
    }

    @Override
    public void onLacerateConsumed(LacerateConsume consume, PerkInstance instance)
    {
        //takes what fits in the empty charges, the rest passes on
        ItemStack stack = consume.weapon;
        int free = QueensRequiemItem.getMaxCharges(stack) - QueensRequiemItem.getCharges(stack);
        QueensRequiemItem.refund(stack, consume.claim(free));
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.DAMAGE, Perk.COOLDOWN, CHARGES);
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance instance)
    {
        return Component.literal("Requiem");
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        return List.of(
                damageLine(stack, instance, Echoes.FORMAT.format(instance.getDamage()), " damage per shot"),
                line("Hits lacerate, lacerated kills refill charges")
        );
    }

    @Override
    public List<Keyword> getKeywords(ItemStack stack, PerkInstance instance)
    {
        return List.of(ECKeywords.PRISMA_DAMAGE, ECKeywords.LACERATE);
    }
}
