package com.wdiscute.echoes.datagen;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.registry.ECDamageTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class DGECDamageTypeTagsProvider extends TagsProvider<DamageType>
{
    public DGECDamageTypeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, ExistingFileHelper existingFileHelper)
    {
        super(output, Registries.DAMAGE_TYPE, lookupProvider, Echoes.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider)
    {
        //echo damage already went through the echoes math, vanilla must not reduce it again
        for (TagKey<DamageType> tag : List.of(
                DamageTypeTags.BYPASSES_ARMOR,
                DamageTypeTags.BYPASSES_SHIELD,
                DamageTypeTags.BYPASSES_EFFECTS,
                DamageTypeTags.BYPASSES_RESISTANCE,
                DamageTypeTags.BYPASSES_ENCHANTMENTS,
                DamageTypeTags.BYPASSES_WOLF_ARMOR))
            tag(tag).add(ECDamageTypes.ECHO, ECDamageTypes.ECHO_NO_KNOCKBACK);

        tag(DamageTypeTags.NO_KNOCKBACK).add(ECDamageTypes.ECHO_NO_KNOCKBACK);
    }
}
