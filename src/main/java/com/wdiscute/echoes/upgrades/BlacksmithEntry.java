package com.wdiscute.echoes.upgrades;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.Rarity;
import com.wdiscute.echoes.forgeunlocks.BlueprintForgeUnlock;
import com.wdiscute.echoes.forgeunlocks.ForgeUnlock;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECDataEntries;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record BlacksmithEntry(List<MaybeStack> forgeCost, List<Tier> tiers, List<ForgeUnlock> unlocks)
{
    public Tier getBase()
    {
        return tiers.stream().filter(o -> o.rarity == Rarity.COMMON).findAny().orElse(Tier.EMPTY);
    }

    public @Nullable Tier getTier(Rarity rarity)
    {
        return tiers.stream().filter(o -> o.rarity == rarity).findAny().orElse(null);
    }

    //null when the rarity is the last one this entry has
    public @Nullable Tier getNext(Rarity rarity)
    {
        return getTier(rarity.next());
    }

    //item of the given tier, tagged with its entry and rarity
    public static ItemStack makeStack(Tier tier, ResourceLocation id)
    {
        ItemStack stack = tier.item().toStack();
        stack.set(ECDataComponents.BLACKSMITH_ENTRY.get(), new Utils.Duo<>(tier.rarity(), id));
        return stack;
    }

    public static boolean isUnlocked(Player player, ResourceLocation id)
    {
        //no requirements, always unlocked
        BlacksmithEntry entry = player.registryAccess().registryOrThrow(Echoes.BLACKSMITH_ENTRY_KEY).get(id);
        if (entry != null && entry.unlocks().isEmpty()) return true;

        return id.equals(ECDataEntries.STARTER_ITEM.get()) || player.getData(ECDataAttachments.UNLOCKED_BLUEPRINTS).contains(id);
    }

    //learns every locked entry whose unlocks are all met
    public static void checkUnlocks(ServerPlayer sp)
    {
        List<ResourceLocation> unlocked = new ArrayList<>(sp.getData(ECDataAttachments.UNLOCKED_BLUEPRINTS));
        boolean learned = false;

        for (Map.Entry<ResourceKey<BlacksmithEntry>, BlacksmithEntry> entry : sp.registryAccess().registryOrThrow(Echoes.BLACKSMITH_ENTRY_KEY).entrySet())
        {
            ResourceLocation id = entry.getKey().location();
            if (id.equals(ECDataEntries.STARTER_ITEM.get())) continue;
            if (unlocked.contains(id)) continue;
            if (entry.getValue().unlocks().isEmpty()) continue;
            if (!entry.getValue().unlocks().stream().allMatch(o -> o.isMet(sp))) continue;

            unlocked.add(id);
            learned = true;
            sp.displayClientMessage(Component.translatable("echoes.blueprint.learned", entry.getValue().getBase().item().toStack().getHoverName()), true);
        }

        if (!learned) return;

        sp.setData(ECDataAttachments.UNLOCKED_BLUEPRINTS, unlocked);
        sp.level().playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
    }

    public static final Codec<BlacksmithEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MaybeStack.CODEC.listOf().fieldOf("forge_cost").forGetter(BlacksmithEntry::forgeCost),
            Tier.CODEC.listOf().fieldOf("tiers").forGetter(BlacksmithEntry::tiers),
            ForgeUnlock.CODEC.listOf().optionalFieldOf("unlocks", List.of(new BlueprintForgeUnlock())).forGetter(BlacksmithEntry::unlocks)
    ).apply(instance, BlacksmithEntry::new));

    public record Tier(Rarity rarity, MaybeStack item, List<MaybeStack> tapCost, int scoreNeeded)
    {
        public static final Tier EMPTY = new Tier(Rarity.COMMON, MaybeStack.EMPTY, List.of(), 0);

        public static final Codec<Tier> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Rarity.CODEC.fieldOf("rarity").forGetter(Tier::rarity),
                MaybeStack.CODEC.fieldOf("item").forGetter(Tier::item),
                MaybeStack.CODEC.listOf().optionalFieldOf("tap_cost", List.of()).forGetter(Tier::tapCost),
                Codec.INT.optionalFieldOf("score_needed", 0).forGetter(Tier::scoreNeeded)
        ).apply(instance, Tier::new));
    }
}
