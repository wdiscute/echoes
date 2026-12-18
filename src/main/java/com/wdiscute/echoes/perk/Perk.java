package com.wdiscute.echoes.perk;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.damage.EchoDamage;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.damage.LacerateConsume;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECDataEntries;
import com.wdiscute.echoes.registry.ECDataMaps;
import com.wdiscute.echoes.registry.ECKeywords;
import com.wdiscute.echoes.perk.totem.TotemPerk;
import com.wdiscute.echoes.souls.SoulReceive;
import com.wdiscute.echoes.timeless.TimelessInstance;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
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

        //add all default perks every player has
        perks.addAll(ECDataEntries.DEFAULT_PERKS.get());

        //add all permanent perks (data attachments)
        perks.addAll(player.getData(ECDataAttachments.PERKS));

        //add all perks from active effects
        for (MobEffectInstance effect : player.getActiveEffects())
            perks.addAll(getEffectPerks(effect));

        //add all perks from weapon data component
        perks.addAll(weaponItem.getOrDefault(ECDataComponents.PERKS, List.of()));

        //add all perks from armor
        perks.addAll(getArmorPerks(player));

        return perks;
    }

    //one stage per effect level, last stage past the end
    public static List<PerkInstance> getEffectPerks(MobEffectInstance effect)
    {
        List<List<PerkInstance>> stages = effect.getEffect().getData(ECDataMaps.EFFECT_PERKS);
        if (stages == null || stages.isEmpty())
            return List.of();

        return stages.get(Math.min(effect.getAmplifier(), stages.size() - 1));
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

    //formats a value stored in ticks as seconds
    public String seconds(PerkInstance instance, String id)
    {
        return Echoes.FORMAT.format(instance.get(id) / 20);
    }

    //translated tooltip line, string args are values drawn in white, component args keep their own style
    public MutableComponent line(String key, Object... args)
    {
        Object[] styled = new Object[args.length];

        for (int i = 0; i < args.length; i++)
        {
            if (args[i] instanceof String value)
                styled[i] = Component.literal(value).withStyle(ChatFormatting.WHITE);
            else
                styled[i] = args[i];
        }

        return Component.translatable(key, styled);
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

    //souls reaching the player, perks claim from it in order and the rest goes to the player's souls
    public void onSoulsReceived(SoulReceive receive, PerkInstance instance)
    {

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

    //ability name, null for perks that are only stats
    @Nullable
    public MutableComponent getTitle(ItemStack stack, PerkInstance instance)
    {
        return null;
    }

    //stat lines, or what the ability does when it has a title
    public abstract List<MutableComponent> getDescription(ItemStack stack, PerkInstance instance);

    //keywords explained next to the display, duplicates across perks are shown once
    public List<Keyword> getKeywords(ItemStack stack, PerkInstance instance)
    {
        //every totem gets the totem keyword
        if (this instanceof TotemPerk)
            return List.of(ECKeywords.TOTEM);

        return List.of();
    }

    //stat lines shown on hover, only for perks without a title
    public List<MutableComponent> getStatLines(ItemStack stack, PerkInstance instance)
    {
        List<MutableComponent> lines = new ArrayList<>();
        if (getTitle(stack, instance) != null)
            return lines;

        for (MutableComponent stat : getDescription(stack, instance))
            lines.add(stat.withStyle(ChatFormatting.GRAY));

        return lines;
    }

    //ability lines shown on hover, the title first and the description below it when details is true
    public List<MutableComponent> getAbilityLines(ItemStack stack, PerkInstance instance, boolean details)
    {
        List<MutableComponent> lines = new ArrayList<>();
        MutableComponent title = getTitle(stack, instance);
        if (title == null)
            return lines;

        lines.add(Component.literal("◆ ").append(title).withStyle(ChatFormatting.DARK_PURPLE));

        if (details)
            for (MutableComponent line : getDescription(stack, instance))
                lines.add(Component.literal("  ").append(line).withStyle(ChatFormatting.GRAY));

        return lines;
    }

    public abstract List<String> getIds();
}
