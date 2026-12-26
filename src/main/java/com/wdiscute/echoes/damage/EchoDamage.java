package com.wdiscute.echoes.damage;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.mixin.LivingEntityAccessor;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECStats;
import com.wdiscute.echoes.timeless.TimelessHearts;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public class EchoDamage
{
    //damage currently being applied, so death events can find the killing blow
    private static final Deque<EchoDamage> APPLYING = new ArrayDeque<>();

    @Nullable
    public final Entity attacker;
    @Nullable
    public Entity directEntity;
    public final ItemStack weapon;
    public LivingEntity target;

    public final Map<ResourceKey<EchoDamageType>, Float> amounts = new LinkedHashMap<>();

    //delivery flags, set by whatever deals the damage
    public boolean triggersPerks = true;
    //only the attacker's armor perks run, not the weapon or permanent ones
    public boolean armorPerksOnly = false;
    public boolean knockback = true;
    public boolean bypassesInvulnerabilityFrames = false;
    public boolean scalesWithAttackStrength = false;
    //perks only boost it, no extra damage or on hit
    public boolean boostsOnly = false;
    public boolean storesFester = true;

    public EchoDamage(@Nullable Entity attacker, @Nullable Entity directEntity, ItemStack weapon)
    {
        this.attacker = attacker;
        this.directEntity = directEntity;
        this.weapon = weapon;
    }

    public EchoDamage add(ResourceKey<EchoDamageType> type, float amount)
    {
        amounts.merge(type, amount, Float::sum);
        return this;
    }

    public EchoDamage direct(Entity entity)
    {
        directEntity = entity;
        return this;
    }

    public EchoDamage noPerks()
    {
        triggersPerks = false;
        return this;
    }

    public EchoDamage armorPerksOnly()
    {
        triggersPerks = true;
        armorPerksOnly = true;
        return this;
    }

    public EchoDamage noKnockback()
    {
        knockback = false;
        return this;
    }

    public EchoDamage bypassInvulnerabilityFrames()
    {
        bypassesInvulnerabilityFrames = true;
        return this;
    }

    public EchoDamage scaleWithAttackStrength()
    {
        scalesWithAttackStrength = true;
        return this;
    }

    public EchoDamage boostsOnly()
    {
        boostsOnly = true;
        return this;
    }

    public EchoDamage noFester()
    {
        storesFester = false;
        return this;
    }

    public EchoDamage copy()
    {
        EchoDamage copy = new EchoDamage(attacker, directEntity, weapon);
        copy.target = target;
        copy.amounts.putAll(amounts);
        copy.triggersPerks = triggersPerks;
        copy.armorPerksOnly = armorPerksOnly;
        copy.knockback = knockback;
        copy.bypassesInvulnerabilityFrames = bypassesInvulnerabilityFrames;
        copy.scalesWithAttackStrength = scalesWithAttackStrength;
        copy.boostsOnly = boostsOnly;
        copy.storesFester = storesFester;
        return copy;
    }

    @Nullable
    public Player getPlayer()
    {
        return attacker instanceof Player player ? player : null;
    }

    public float total()
    {
        float total = 0;
        for (float amount : amounts.values())
            total += amount;
        return total;
    }

    //flat reduction taken once from every matching reducible type, split by how much each one deals
    public void reduce(float amount, Predicate<ResourceKey<EchoDamageType>> types)
    {
        if (amount <= 0) return;

        float matching = 0;
        for (Map.Entry<ResourceKey<EchoDamageType>, Float> entry : amounts.entrySet())
            if (canReduce(entry.getKey(), types))
                matching += entry.getValue();

        if (matching <= 0) return;

        float cut = Math.min(amount, matching);

        for (Map.Entry<ResourceKey<EchoDamageType>, Float> entry : amounts.entrySet())
            if (canReduce(entry.getKey(), types))
                entry.setValue(entry.getValue() - cut * entry.getValue() / matching);
    }

    //flat increase added once, split between every type by how much each one deals
    public void increase(float amount)
    {
        if (amount <= 0) return;

        float total = total();
        if (total <= 0) return;

        for (Map.Entry<ResourceKey<EchoDamageType>, Float> entry : amounts.entrySet())
            entry.setValue(entry.getValue() + amount * entry.getValue() / total);
    }

    private boolean canReduce(ResourceKey<EchoDamageType> type, Predicate<ResourceKey<EchoDamageType>> types)
    {
        return types.test(type) && EchoDamageType.isReducible(target.level(), type);
    }

    //multiplies every type, keeps the split between them
    public void scale(float multiplier)
    {
        amounts.replaceAll((k, v) -> v * multiplier);
    }

    public boolean apply(LivingEntity target)
    {
        this.target = target;

        if (target.level().isClientSide()) return false;

        DamageSource source = createSource(target);

        //don't run perks on something that can't be hurt
        if (target.isInvulnerableTo(source) || target.isDeadOrDying())
            return false;

        //perks only work in timeless
        boolean timeless = target.level().dimension().equals(Echoes.TIMELESS);
        Player player = getPlayer();

        List<PerkInstance> attackerPerks = List.of();
        if (timeless && triggersPerks && player != null)
            attackerPerks = armorPerksOnly ? Perk.getArmorPerks(player) : Perk.getActivePerks(player, weapon);

        //attacker perks add damage of their own type
        float strength = scalesWithAttackStrength && player != null ? player.getAttackStrengthScale(0.5F) : 1;
        if (!boostsOnly)
        {
            for (PerkInstance perk : attackerPerks)
            {
                float extra = perk.perk().addDamage(this, perk);
                if (extra != 0)
                    add(perk.perk().getDamageType(weapon, perk), extra * strength);
            }
        }

        //then attacker perks boost the total of their type
        for (PerkInstance perk : attackerPerks)
            perk.perk().boostDamage(this, perk);

        int absorbed = 0;
        if (timeless && target instanceof Player targetPlayer)
        {
            //soul hearts absorb first
            float total = total();
            if (total > 0)
            {
                absorbed = TimelessHearts.getAbsorbedDamage(targetPlayer, (int) total);
                scale((total - absorbed) / total);
            }

            //then the target's reductions
            for (PerkInstance perk : Perk.getActivePerks(targetPlayer, targetPlayer.getMainHandItem()))
                perk.perk().reduceDamage(this, perk);
        }

        //stop before spending soul hearts and perk costs
        if (isBlockedByInvulnerabilityFrames(source))
            return false;

        if (absorbed > 0 && target instanceof Player targetPlayer)
            TimelessHearts.consumeSoulHP(targetPlayer, absorbed);

        if (!boostsOnly)
            for (PerkInstance perk : attackerPerks)
                perk.perk().onHit(this, perk);

        float total = total();
        if (total <= 0) return false;

        if (bypassesInvulnerabilityFrames)
            target.invulnerableTime = 0;

        APPLYING.push(this);
        try
        {
            boolean hurt = target.hurt(source, total);

            if (hurt && player != null)
                awardDamageStats(player);

            //festering targets store part of the sculk damage players deal
            if (hurt && player != null && storesFester)
                Fester.store(target, amounts.getOrDefault(ECDamageTypes.SCULK, 0f));

            return hurt;
        }
        finally
        {
            APPLYING.pop();
        }
    }

    //same check vanilla does, stronger hits still go through
    private boolean isBlockedByInvulnerabilityFrames(DamageSource source)
    {
        if (bypassesInvulnerabilityFrames) return false;
        if (source.is(DamageTypeTags.BYPASSES_COOLDOWN)) return false;
        if (target.invulnerableTime <= 10) return false;

        return total() <= ((LivingEntityAccessor) target).echoes$getLastHurt();
    }

    //damage dealt stats, times 10
    private void awardDamageStats(Player player)
    {
        player.awardStat(ECStats.SCULK_DAMAGE_DEALT.get(), Math.round(amounts.getOrDefault(ECDamageTypes.SCULK, 0f) * 10));
        player.awardStat(ECStats.PRISMA_DAMAGE_DEALT.get(), Math.round(amounts.getOrDefault(ECDamageTypes.PRISMA, 0f) * 10));
        player.awardStat(ECStats.LACERATE_DAMAGE_DEALT.get(), Math.round(amounts.getOrDefault(ECDamageTypes.LACERATE, 0f) * 10));
        player.awardStat(ECStats.SOUL_DAMAGE_DEALT.get(), Math.round(amounts.getOrDefault(ECDamageTypes.SOUL, 0f) * 10));

        //total damage dealt of every type
        Map<ResourceKey<EchoDamageType>, Float> dealt = new HashMap<>(player.getData(ECDataAttachments.DAMAGE_DEALT));
        amounts.forEach((type, amount) -> dealt.merge(type, amount, Float::sum));
        player.setData(ECDataAttachments.DAMAGE_DEALT, dealt);
    }

    private DamageSource createSource(LivingEntity target)
    {
        return target.damageSources().source(knockback ? ECDamageTypes.ECHO : ECDamageTypes.ECHO_NO_KNOCKBACK,
                attacker, directEntity == null ? attacker : directEntity);
    }

    //the hit currently being applied, null outside of apply
    @Nullable
    public static EchoDamage current()
    {
        return APPLYING.peek();
    }

    //vanilla damage that should be rerouted through echo damage instead
    public static boolean shouldCapture(LivingEntity target, DamageSource source)
    {
        if (target.level().isClientSide()) return false;
        if (!target.level().dimension().equals(Echoes.TIMELESS)) return false;
        if (source.is(ECDamageTypes.ECHO) || source.is(ECDamageTypes.ECHO_NO_KNOCKBACK)) return false;

        //void and /kill stay vanilla
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    //builds echo damage from a vanilla hit, mobs use their own type, everything else is physical
    public static EchoDamage fromVanilla(DamageSource source, float amount)
    {
        Entity attacker = source.getEntity();
        Entity direct = source.getDirectEntity();
        ItemStack weapon = source.getWeaponItem() == null ? ItemStack.EMPTY : source.getWeaponItem();

        ResourceKey<EchoDamageType> type = attacker instanceof EchoAttacker echoAttacker
                ? echoAttacker.getMeleeDamageType()
                : ECDamageTypes.PHYSICAL;

        EchoDamage damage = new EchoDamage(attacker, direct, weapon);

        boolean swing = attacker instanceof Player && direct == attacker;

        //echo weapon swings only deal perk damage
        if (!swing || !weapon.has(ECDataComponents.PERKS))
            damage.add(type, amount);

        //player swings
        if (swing)
            damage.scaleWithAttackStrength();

        if (source.is(DamageTypeTags.NO_KNOCKBACK))
            damage.noKnockback();

        return damage;
    }
}
