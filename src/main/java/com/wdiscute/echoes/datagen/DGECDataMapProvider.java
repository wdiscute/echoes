package com.wdiscute.echoes.datagen;

import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECDataMaps;
import com.wdiscute.echoes.registry.ECItems;
import com.wdiscute.echoes.registry.ECMobEffects;
import com.wdiscute.echoes.registry.ECPerks;
import com.wdiscute.utils.Utils;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.DataMapProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class DGECDataMapProvider extends DataMapProvider
{
    public DGECDataMapProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider)
    {
        super(packOutput, lookupProvider);
    }

    @Override
    protected void gather(HolderLookup.Provider provider)
    {
        builder(ECDataMaps.EFFECT_PERKS)
                .add(ECMobEffects.RESONANCE, stages(ECPerks.PERCENT_SCULK_DAMAGE, Perk.VALUE, 10, 25, 50, 75, 100), false)
                .add(ECMobEffects.REFRACTION, stages(ECPerks.PERCENT_PRISMA_DAMAGE, Perk.VALUE, 10, 25, 50, 75, 100), false)
                .add(ECMobEffects.HAUNTING, stages(ECPerks.PERCENT_SOUL_DAMAGE, Perk.VALUE, 10, 25, 50, 75, 100), false)

                .add(ECMobEffects.DISSONANCE, stages(ECPerks.PERCENT_SCULK_DAMAGE_TAKEN, Perk.VALUE, 10, 25, 50, 75, 100), false)
                .add(ECMobEffects.FRACTURE, stages(ECPerks.PERCENT_PRISMA_DAMAGE_TAKEN, Perk.VALUE, 10, 25, 50, 75, 100), false)
                .add(ECMobEffects.SEVERANCE, stages(ECPerks.PERCENT_SOUL_DAMAGE_TAKEN, Perk.VALUE, 10, 25, 50, 75, 100), false)

                .add(ECMobEffects.HARVEST, stages(ECPerks.EXTRA_PERCENTAGE_SOULS, Perk.VALUE, 0.1f, 0.25f, 0.5f, 0.75f, 1f), false)
                .add(ECMobEffects.FAMINE, stages(ECPerks.EXTRA_PERCENTAGE_SOULS, Perk.VALUE, -0.1f, -0.25f, -0.5f, -0.75f, -1f), false);

        //percent of the time left and flat seconds a closed portal loses when fed
        builder(ECDataMaps.PORTAL_FEEDING)
                .add(ECItems.SCULK_SPAWN, new Utils.Duo<>(0f, 60), false);
    }

    //one stage per value, effect level I uses the first
    private static List<List<PerkInstance>> stages(Holder<Perk> perk, String id, float... values)
    {
        List<List<PerkInstance>> stages = new ArrayList<>();
        for (float value : values)
            stages.add(List.of(new PerkInstance(perk, id, value)));
        return stages;
    }
}
