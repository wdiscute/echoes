package com.wdiscute.echoes.perk.generic;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.TimelessManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ExtraTicksPerKillPerk extends Perk
{
    @Override
    public void onEntityKilled(@NotNull EchoDamage killingBlow, PerkInstance instance)
    {
        Player killer = killingBlow.getPlayer();
        if (killer == null) return;

        TimelessInstance closest = TimelessManager.getClosest(killer.level().getServer(), killer.blockPosition());
        if(closest != null && closest.timeToExit != Long.MAX_VALUE && killer.level() instanceof ServerLevel sl)
            closest.setTime(sl, closest.timeToExit + (long) instance.getValue());
        super.onEntityKilled(killingBlow, instance);
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance value)
    {
        return Component.translatable("echoes.perk.extra_ticks_per_kill.title");
    }

    @Override
    public String format(PerkInstance instance, String id)
    {
        return "[" + Echoes.FORMAT.format(instance.get(id) / 20) + "]";
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance amplifiers)
    {
        return List.of(line("echoes.perk.extra_ticks_per_kill.description", num(amplifiers, Perk.VALUE)));
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.VALUE);
    }
}
