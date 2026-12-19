package com.wdiscute.echoes.damage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.registry.ECDamageTypes;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECStats;
import net.minecraft.Util;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public record Fester(float stored, long end, UUID owner, ItemStack weapon)
{
    public static final Codec<Fester> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.FLOAT.fieldOf("stored").forGetter(Fester::stored),
                    Codec.LONG.fieldOf("end").forGetter(Fester::end),
                    UUIDUtil.CODEC.fieldOf("owner").forGetter(Fester::owner),
                    ItemStack.OPTIONAL_CODEC.fieldOf("weapon").forGetter(Fester::weapon)
            ).apply(instance, Fester::new)
    );

    //only the stored damage syncs
    public static final StreamCodec<RegistryFriendlyByteBuf, Fester> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, Fester::stored,
            ByteBufCodecs.VAR_LONG, Fester::end,
            (stored, end) -> new Fester(stored, end, Util.NIL_UUID, ItemStack.EMPTY)
    );

    //starts or refreshes it, the last player to apply it owns it, carried is added to the stored damage
    public static void apply(LivingEntity entity, Player player, ItemStack weapon, int ticks, float carried)
    {
        float stored = carried;
        if (entity.hasData(ECDataAttachments.FESTER))
            stored += entity.getData(ECDataAttachments.FESTER).stored;

        entity.setData(ECDataAttachments.FESTER, new Fester(stored, entity.level().getGameTime() + ticks, player.getUUID(), weapon));
    }

    //stores 20% of the sculk damage dealt
    public static void store(LivingEntity entity, float sculkDamage)
    {
        if (!entity.hasData(ECDataAttachments.FESTER)) return;
        if (sculkDamage <= 0) return;

        Fester fester = entity.getData(ECDataAttachments.FESTER);
        entity.setData(ECDataAttachments.FESTER, new Fester(fester.stored + sculkDamage * 0.2F, fester.end, fester.owner, fester.weapon));
    }

    public static void tick(LivingEntity entity)
    {
        Fester fester = entity.getData(ECDataAttachments.FESTER);
        if (entity.level().getGameTime() < fester.end) return;

        entity.removeData(ECDataAttachments.FESTER);
        if (fester.stored <= 0) return;

        burstEffects(entity, fester.stored);

        //stored damage again, boosted by the owner's perks
        Player owner = entity.level().getPlayerByUUID(fester.owner);
        EchoDamage damage = new EchoDamage(owner, null, fester.weapon)
                .add(ECDamageTypes.SCULK, fester.stored)
                .boostsOnly()
                .noFester()
                .noKnockback()
                .bypassInvulnerabilityFrames();

        if (damage.apply(entity) && owner != null)
            owner.awardStat(ECStats.FESTER_DAMAGE_DEALT.get(), Math.round(damage.total() * 10));
    }

    //soft burst of sculk, more stored more particles
    public static void burstEffects(LivingEntity entity, float stored)
    {
        if (entity.level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.SCULK_CHARGE_POP, entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(),
                    10 + Math.min(Math.round(stored), 30), entity.getBbWidth() / 2, entity.getBbHeight() / 3, entity.getBbWidth() / 2, 0.05);
            sl.sendParticles(ParticleTypes.SCULK_SOUL, entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(),
                    4, 0.2, 0.2, 0.2, 0.05);
        }

        entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.SCULK_BLOCK_BREAK, SoundSource.PLAYERS, 1, 0.5F);
        entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1, 0.6F);
    }
}
