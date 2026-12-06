package com.wdiscute.echoes.datagen;

import com.wdiscute.echoes.ECTags;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.registry.ECItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class DGECItemTagsProvider extends ItemTagsProvider
{

    public DGECItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, CompletableFuture<TagLookup<Block>> blockTags, @Nullable ExistingFileHelper existingFileHelper)
    {
        super(output, lookupProvider, blockTags, Echoes.MOD_ID, existingFileHelper);
    }
    @Override
    protected void addTags(HolderLookup.Provider provider)
    {
        tag(ECTags.REMOVED_ON_TIMELESS_EXIT)
                .add(Items.POTION)
                .add(Items.GLASS_BOTTLE)
        ;

        tag(ItemTags.HEAD_ARMOR)
                .add(ECItems.TIMELOST_HELMET.get())
                .add(ECItems.FORSAKEN_HELMET.get())
                .add(ECItems.QUEENS_CIRCLET.get())
        ;

        tag(ItemTags.CHEST_ARMOR)
                .add(ECItems.TIMELOST_CHESTPLATE.get())
                .add(ECItems.FORSAKEN_CHESTPLATE.get())
                .add(ECItems.QUEENS_KIRTLE.get())
        ;

        tag(ItemTags.LEG_ARMOR)
                .add(ECItems.TIMELOST_LEGGINGS.get())
                .add(ECItems.FORSAKEN_LEGGINGS.get())
                .add(ECItems.QUEENS_DRAPES.get())
        ;

        tag(ItemTags.FOOT_ARMOR)
                .add(ECItems.TIMELOST_BOOTS.get())
                .add(ECItems.FORSAKEN_BOOTS.get())
                .add(ECItems.QUEENS_HEELS.get())
        ;

    }
}
