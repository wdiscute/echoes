package com.wdiscute.echoes.blocks.prismastorage;

import com.wdiscute.echoes.Echoes;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.level.block.state.properties.ChestType;

public class PrismaStorageRenderer extends ChestRenderer<PrismaStorageBlockEntity>
{
    private final Material material = new Material(Sheets.CHEST_SHEET, Echoes.rl("entity/chest/prisma_storage"));

    public PrismaStorageRenderer(BlockEntityRendererProvider.Context context)
    {
        super(context);
    }

    @Override
    protected Material getMaterial(PrismaStorageBlockEntity blockEntity, ChestType chestType)
    {
        return material;
    }
}
