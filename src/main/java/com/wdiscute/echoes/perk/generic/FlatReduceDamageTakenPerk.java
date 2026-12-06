package com.wdiscute.echoes.perk.generic;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.registry.ECDamageTypes;
import net.minecraft.resources.ResourceKey;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.perk.SimplePerk;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Set;

public class FlatReduceDamageTakenPerk extends SimplePerk
{
    //null reduces every type
    @Nullable
    private final Set<ResourceKey<EchoDamageType>> types;

    public FlatReduceDamageTakenPerk(@Nullable Set<ResourceKey<EchoDamageType>> types)
    {
        this.types = types;
    }

    @Override
    public void reduceDamage(@NotNull EchoDamage damage, PerkInstance instance)
    {
        damage.reduce(instance.getValue(), o -> types == null || types.contains(o));
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.VALUE);
    }

    @Override
    public List<MutableComponent> getTooltip(ItemStack stack, PerkInstance value)
    {
        String amount = "-" + Echoes.FORMAT.format(value.getValue());

        //single type names it, several or all is just damage taken
        if (types != null && types.size() == 1)
            return List.of(Component.empty()
                    .append(line("%s ", amount))
                    .append(EchoDamageType.name(types.iterator().next()))
                    .append(" damage taken"));

        return List.of(line("%s damage taken", amount));
    }
}
