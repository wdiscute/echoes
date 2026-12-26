package com.wdiscute.echoes.perk.unique;

import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.damage.Lacerate;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.perk.Keyword;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.registry.ECKeywords;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class QueensFinalePerk extends Perk
{
    //damage is dealt per lacerate stack consumed

    @Override
    public ResourceKey<EchoDamageType> getDamageType(ItemStack weapon, PerkInstance instance)
    {
        return ECDamageTypes.LACERATE;
    }

    //runs as a boost so armor and other boosts after it also apply to the burst
    @Override
    public void boostDamage(@NotNull EchoDamage damage, PerkInstance instance)
    {
        //only melee swings, projectiles and abilities don't have the player as the direct entity
        Player player = damage.getPlayer();
        if (player == null || damage.directEntity != player) return;

        int stacks = Lacerate.getStacks(damage.target);
        if (stacks <= 0) return;

        //add every stack to this hit
        damage.add(ECDamageTypes.LACERATE, stacks * instance.getDamage());

        //bursting doubles all lacerate damage of this hit
        damage.amounts.computeIfPresent(ECDamageTypes.LACERATE, (k, v) -> v * 2);
    }

    @Override
    public void onHit(@NotNull EchoDamage damage, PerkInstance instance)
    {
        Player player = damage.getPlayer();
        if (player == null || damage.directEntity != player) return;

        int stacks = Lacerate.getStacks(damage.target);
        if (stacks <= 0) return;

        //consume every stack
        Lacerate.addStacks(damage.target, -stacks);
        Lacerate.explode(damage.target, player, stacks);
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance instance)
    {
        return Component.translatable("echoes.perk.queens_finale.title");
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        return List.of(
                line("echoes.perk.queens_finale.description", num(instance, Perk.DAMAGE), EchoDamageType.name(getDamageType(stack, instance)))
        );
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.DAMAGE);
    }

    @Override
    public List<Keyword> getKeywords(ItemStack stack, PerkInstance instance)
    {
        return List.of(ECKeywords.LACERATE_DAMAGE, ECKeywords.LACERATE);
    }
}
