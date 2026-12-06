package com.wdiscute.echoes.perk;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.damage.LacerateConsume;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECPerkTags;
import com.wdiscute.echoes.perk.totem.TotemPerk;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceKey;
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
        perks.addAll(getArmorPerks(player));

        //todo add off-hand item??? probably not

        return perks;
    }

    //perks from the 4 armor slots only
    public static List<PerkInstance> getArmorPerks(@NotNull Player player)
    {
        List<PerkInstance> perks = new ArrayList<>();

        perks.addAll(player.getItemBySlot(EquipmentSlot.FEET).getOrDefault(ECDataComponents.PERKS, List.of()));
        perks.addAll(player.getItemBySlot(EquipmentSlot.LEGS).getOrDefault(ECDataComponents.PERKS, List.of()));
        perks.addAll(player.getItemBySlot(EquipmentSlot.CHEST).getOrDefault(ECDataComponents.PERKS, List.of()));
        perks.addAll(player.getItemBySlot(EquipmentSlot.HEAD).getOrDefault(ECDataComponents.PERKS, List.of()));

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

    //tooltip line for damage of this perk's type, e.g. "+4 Sculk damage"
    public MutableComponent damageLine(ItemStack stack, PerkInstance instance, String value, String suffix)
    {
        return Component.empty()
                .append(Component.literal(value).withStyle(ChatFormatting.WHITE))
                .append(" ")
                .append(EchoDamageType.name(getDamageType(stack, instance)))
                .append(suffix);
    }

    //type of the damage this perk deals or adds
    public ResourceKey<EchoDamageType> getDamageType(ItemStack weapon, PerkInstance instance)
    {
        return ECDamageTypes.PHYSICAL;
    }

    //killingBlow is the hit that killed, or an empty one from the closest player when it wasn't a player
    public void onEntityKilled(@NotNull EchoDamage killingBlow, PerkInstance instance)
    {

    }

    //damage added to the attacker's hits, of this perk's damage type
    public float addDamage(@NotNull EchoDamage damage, PerkInstance instance)
    {
        return 0;
    }

    //multiplies the attacker's damage, runs after every perk added its flat damage
    public void boostDamage(@NotNull EchoDamage damage, PerkInstance instance)
    {

    }

    //runs after damage is calculated and right before it's applied
    public void onHit(@NotNull EchoDamage damage, PerkInstance instance)
    {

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

    //reduce damage the player takes, see EchoDamage#reduce
    public void reduceDamage(@NotNull EchoDamage damage, PerkInstance instance)
    {

    }

    //weapons with a perk that reacts get a chance to claim lacerate stacks consumed by their holder's kill
    public boolean reactsToLacerate()
    {
        return false;
    }

    public void onLacerateConsumed(LacerateConsume consume, PerkInstance instance)
    {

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

    //keywords explained next to the display, duplicates across perks are shown once
    public List<PerkTag> getTags(ItemStack stack, PerkInstance instance)
    {
        //every totem gets the totem tag
        if (this instanceof TotemPerk)
            return List.of(ECPerkTags.TOTEM);

        return List.of();
    }

    //stat lines shown on hover, only for perks without an extended tooltip
    public List<MutableComponent> getStatLines(ItemStack stack, PerkInstance instance)
    {
        List<MutableComponent> lines = new ArrayList<>();
        if (!getShopExtendedTooltip(stack, instance).isEmpty())
            return lines;

        List<MutableComponent> stats = getItemTooltip(stack, instance);
        if (stats != null)
            for (MutableComponent stat : stats)
                lines.add(stat.withStyle(ChatFormatting.GRAY));

        return lines;
    }

    //ability lines shown on hover, the name first and the description below it when details is true
    public List<MutableComponent> getAbilityLines(ItemStack stack, PerkInstance instance, boolean details)
    {
        List<MutableComponent> lines = new ArrayList<>();
        List<MutableComponent> extended = getShopExtendedTooltip(stack, instance);
        if (extended.isEmpty())
            return lines;

        //first line is the ability name
        MutableComponent name = extended.getFirst().copy().withStyle(s -> s.withBold(false));
        lines.add(Component.literal("◆ ").append(name).withStyle(ChatFormatting.DARK_PURPLE));

        if (details)
            for (int i = 1; i < extended.size(); i++)
                lines.add(Component.literal("  ").append(extended.get(i)).withStyle(ChatFormatting.GRAY));

        return lines;
    }

    public abstract List<String> getIds();
}
