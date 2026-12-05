package com.wdiscute.echoes.perk;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public abstract class Perk
{
    public static final String DAMAGE = "damage";
    public static final String VALUE = "value";
    public static final String HEAL = "heal";
    public static final String COST = "cost";
    public static final String DURATION = "duration";
    public static final String COOLDOWN = "cooldown";
    public static final String RANGE = "range";

    public static List<PerkInstance> getActivePerks(@NotNull Player player, @NotNull ItemStack weaponItem)
    {
        List<PerkInstance> perks = new ArrayList<>();

        //add all permanent perks (data attachments)
        perks.addAll(player.getData(ECDataAttachments.PERKS));

        //add all perks from weapon data component
        perks.addAll(weaponItem.getOrDefault(ECDataComponents.PERKS, List.of()));

        //add all perks from armor
        perks.addAll(player.getItemBySlot(EquipmentSlot.FEET).getOrDefault(ECDataComponents.PERKS, List.of()));
        perks.addAll(player.getItemBySlot(EquipmentSlot.LEGS).getOrDefault(ECDataComponents.PERKS, List.of()));
        perks.addAll(player.getItemBySlot(EquipmentSlot.BODY).getOrDefault(ECDataComponents.PERKS, List.of()));
        perks.addAll(player.getItemBySlot(EquipmentSlot.HEAD).getOrDefault(ECDataComponents.PERKS, List.of()));

        //todo add off-hand item??? probably not

        return perks;
    }

    public String format(PerkInstance instance, String id)
    {
        return "[" + Echoes.FORMAT.format(instance.get(id)) + "]";
    }

    public String num(PerkInstance instance, String id)
    {
        return Echoes.FORMAT.format(instance.get(id));
    }

    //tooltip line where every %s is replaced by a value in white, the rest keeps the color of wherever it's drawn
    public MutableComponent line(String text, String... values)
    {
        MutableComponent line = Component.empty();
        String[] parts = text.split("%s", -1);

        for (int i = 0; i < parts.length; i++)
        {
            line.append(parts[i]);

            if (i < values.length)
                line.append(Component.literal(values[i]).withStyle(ChatFormatting.WHITE));
        }

        return line;
    }

    public void onEntityKilled(@NotNull Player killer, @NotNull ItemStack weapon, @NotNull Entity entityKilled, PerkInstance value)
    {

    }

    public float addDamage(@NotNull Player player, @NotNull ItemStack weapon, @NotNull Entity entity, PerkInstance value)
    {
        return 0;
    }

    public float addFlatSouls(Player player, ItemStack weapon, @Nullable LivingEntity entityKilled, PerkInstance instance, float currentSouls)
    {
        return 0;
    }

    public float addPercentSouls(Player player, ItemStack weapon, @Nullable LivingEntity entityKilled, PerkInstance instance, float currentSouls)
    {
        return 0;
    }

    public float addFlatSoulsReduction(Player player, PerkInstance instance, float soulsToBeConsumed)
    {
        return 0;
    }

    public float addPercentSoulsReduction(Player player, PerkInstance instance, float soulsToBeConsumed)
    {
        return 0;
    }

    public float reduceDamage(Player player, PerkInstance instance)
    {
        return 0;
    }

    public void onNewInstanceEntered(ServerPlayer player, PerkInstance instance, TimelessInstance timelessInstance)
    {
    }

    public float addChestRolls(Player player, PerkInstance instance)
    {
        return 0;
    }

    public abstract List<MutableComponent> getItemTooltip(ItemStack stack, PerkInstance instance);

    public abstract List<MutableComponent> getShopTooltip(ItemStack stack, PerkInstance instance);

    public List<MutableComponent> getShopExtendedTooltip(ItemStack stack, PerkInstance instance)
    {
        return List.of();
    }

    public abstract List<String> getIds();
}
