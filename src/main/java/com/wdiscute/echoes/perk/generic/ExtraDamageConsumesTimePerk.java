package com.wdiscute.echoes.perk.generic;

import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.TimelessManager;
import com.wdiscute.echoes.timeless.type.TimedTimelessType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ExtraDamageConsumesTimePerk extends Perk
{
    @Override
    public float addDamage(@NotNull EchoDamage damage, PerkInstance instance)
    {
        Player player = damage.getPlayer();
        if (player == null) return 0;

        TimelessInstance closest = TimelessManager.getClosest(player.level().getServer(), player.blockPosition());
        if (closest != null && closest.type instanceof TimedTimelessType)
            return instance.getDamage();
        return 0;
    }

    @Override
    public void onHit(@NotNull EchoDamage damage, PerkInstance instance)
    {
        Player player = damage.getPlayer();
        if (player == null) return;

        TimelessInstance closest = TimelessManager.getClosest(player.level().getServer(), player.blockPosition());
        if (closest != null && player.level() instanceof ServerLevel sl)
            closest.addTime(sl, -(long) instance.getCost());
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance instance)
    {
        return Component.translatable("echoes.perk.extra_damage_consumes_time.title");
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.COST, Perk.DAMAGE);
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        return List.of(line("echoes.perk.extra_damage_consumes_time.description", num(instance, Perk.COST), num(instance, Perk.DAMAGE)));
    }
}
