package com.wdiscute.echoes.perk.unique;

import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECPerks;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class EchoBladePerk extends Perk
{
    public static final String ECHO_DAMAGE = "echo_damage";
    public static final String PRISMA_DAMAGE = "prisma_damage";

    public static final String ECHO_EXTRA_DAMAGE = "echo_extra_damage";
    public static final String ECHO_SOULS_COST = "echo_souls_cost";

    public static final String PRISMA_SOULS_PERCENTAGE = "prisma_souls_percentage";
    public static final String PRISMA_SOULS_FLAT = "prisma_souls_flat";


    @Override
    public List<String> getIds()
    {
        return List.of(ECHO_DAMAGE, PRISMA_DAMAGE, ECHO_EXTRA_DAMAGE, ECHO_SOULS_COST, PRISMA_SOULS_PERCENTAGE, PRISMA_SOULS_FLAT);
    }

    @Override
    public void onEntityKilled(@NotNull EchoDamage killingBlow, PerkInstance instance)
    {
        Player player = killingBlow.getPlayer();
        ItemStack stack = killingBlow.weapon;
        if (player == null || !stack.getOrDefault(ECDataComponents.PERKS, List.<PerkInstance>of()).contains(instance)) return;

        boolean isPrisma = stack.getOrDefault(ECDataComponents.IS_PRISMA_BLADE, false);
        //swap is_prisma_blade
        stack.set(ECDataComponents.IS_PRISMA_BLADE, !isPrisma);

        List<PerkInstance> newPerks = new ArrayList<>();

        if (!isPrisma)
        {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1, 2);
            newPerks.add(new PerkInstance(ECPerks.EXTRA_PRISMA_DAMAGE, Perk.DAMAGE, instance.get(PRISMA_DAMAGE)));
            newPerks.add(new PerkInstance(ECPerks.EXTRA_PERCENTAGE_SOULS, Perk.VALUE, instance.get(PRISMA_SOULS_PERCENTAGE)));
            newPerks.add(new PerkInstance(ECPerks.EXTRA_FLAT_SOULS, Perk.VALUE, instance.get(PRISMA_SOULS_FLAT)));
            newPerks.add(instance);
        }
        else
        {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1, 2);
            newPerks.add(new PerkInstance(ECPerks.EXTRA_SCULK_DAMAGE, Perk.DAMAGE, instance.get(ECHO_DAMAGE)));
            newPerks.add(new PerkInstance(ECPerks.EXTRA_DAMAGE_CONSUMES_SOULS, Map.of(
                    Perk.COST, instance.get(ECHO_SOULS_COST),
                    Perk.DAMAGE, instance.get(ECHO_EXTRA_DAMAGE)
            )));
            newPerks.add(instance);
        }

        stack.set(ECDataComponents.PERKS, newPerks);
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance value)
    {
        return Component.translatable("echoes.perk.echo_blade.title");
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        if (stack.getOrDefault(ECDataComponents.IS_PRISMA_BLADE, false))
            return List.of(Component.translatable("echoes.perk.echo_blade.description.echo"));

        return List.of(Component.translatable("echoes.perk.echo_blade.description.prisma"));
    }
}
