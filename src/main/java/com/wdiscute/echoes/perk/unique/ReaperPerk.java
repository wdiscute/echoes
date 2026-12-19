package com.wdiscute.echoes.perk.unique;

import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.Fester;
import com.wdiscute.echoes.perk.Keyword;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECKeywords;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ReaperPerk extends Perk
{
    @Override
    public void onEntityKilled(@NotNull EchoDamage killingBlow, PerkInstance instance)
    {
        LivingEntity entity = killingBlow.target;
        Player player = killingBlow.getPlayer();
        if (player == null) return;
        if (!entity.hasData(ECDataAttachments.FESTER)) return;

        float stored = entity.getData(ECDataAttachments.FESTER).stored();
        entity.removeData(ECDataAttachments.FESTER);
        if (stored <= 0) return;

        Fester.burstEffects(entity, stored);

        float range = instance.getRange();
        List<LivingEntity> targets = entity.level().getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(range),
                o -> o != entity && o.isAlive() && !(o instanceof Player) && o.distanceTo(entity) < range);

        for (LivingEntity target : targets)
        {
            //fester with the stored damage carried over, then the stored damage as a hit
            Fester.apply(target, player, killingBlow.weapon, (int) instance.get(Perk.DURATION), stored);

            new EchoDamage(player, null, killingBlow.weapon)
                    .add(ECDamageTypes.SCULK, stored)
                    .noPerks()
                    .noKnockback()
                    .bypassInvulnerabilityFrames()
                    .apply(target);
        }
    }

    @Override
    public List<String> getIds()
    {
        return List.of(Perk.RANGE, Perk.DURATION);
    }

    @Override
    public MutableComponent getTitle(ItemStack stack, PerkInstance instance)
    {
        return Component.translatable("echoes.perk.reaper.title");
    }

    @Override
    public List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance)
    {
        return List.of(
                line("echoes.perk.reaper.description.1", num(instance, Perk.RANGE)),
                line("echoes.perk.reaper.description.2", seconds(instance, Perk.DURATION))
        );
    }

    @Override
    public List<Keyword> getKeywords(ItemStack stack, PerkInstance instance)
    {
        return List.of(ECKeywords.FESTER);
    }
}
