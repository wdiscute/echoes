package com.wdiscute.echoes.perk.unique;

import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.damage.Lacerate;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.perk.PerkTag;
import com.wdiscute.echoes.perk.SimplePerk;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.registry.ECPerkTags;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class QueensFinalePerk extends SimplePerk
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

        //consume every stack and add it to this hit
        Lacerate.addStacks(damage.target, -stacks);
        damage.add(ECDamageTypes.LACERATE, stacks * instance.getDamage());

        //bursting doubles all lacerate damage of this hit
        damage.amounts.computeIfPresent(ECDamageTypes.LACERATE, (k, v) -> v * 2);

        Lacerate.burstEffects(damage.target, stacks);
    }

    @Override
    public List<MutableComponent> getTooltip(ItemStack stack, PerkInstance instance)
    {
        return List.of(Component.literal("Finale").withStyle(ChatFormatting.DARK_PURPLE).withStyle(ChatFormatting.BOLD));
    }

    @Override
    public List<MutableComponent> getShopExtendedTooltip(ItemStack stack, PerkInstance instance)
    {
        List<MutableComponent> list = new ArrayList<>();

        list.add(Component.literal("Finale").withStyle(ChatFormatting.DARK_PURPLE).withStyle(ChatFormatting.BOLD));
        list.add(line("Hits burst all lacerate stacks for ").append(damageLine(stack, instance, num(instance, Perk.DAMAGE), " damage each")));
        list.add(line("Bursting doubles the hit's Lacerate damage"));

        return list;
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.DAMAGE);
    }

    @Override
    public List<PerkTag> getTags(ItemStack stack, PerkInstance instance)
    {
        return List.of(ECPerkTags.LACERATE_DAMAGE, ECPerkTags.LACERATE);
    }
}
