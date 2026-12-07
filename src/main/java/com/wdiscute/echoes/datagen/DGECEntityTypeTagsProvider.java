package com.wdiscute.echoes.datagen;

import com.wdiscute.echoes.ECTags;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.registry.ECEntities;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EntityTypeTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class DGECEntityTypeTagsProvider extends EntityTypeTagsProvider
{
    public DGECEntityTypeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, @Nullable ExistingFileHelper existingFileHelper)
    {
        super(output, lookupProvider, Echoes.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider)
    {
        tag(ECTags.SCULK_ENEMIES)
                .add(ECEntities.SCULKED.get())
                .add(ECEntities.HOLLOWED.get())
                .add(ECEntities.SCULKED_TRADER.get())
        ;

        tag(ECTags.PRISMA_ENEMIES)
                .add(ECEntities.WATCHER.get())
        ;
    }
}
