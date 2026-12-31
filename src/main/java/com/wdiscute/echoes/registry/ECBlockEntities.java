package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.blocks.PrismaPaneBlock;
import com.wdiscute.echoes.blocks.casket.CasketBlockEntity;
import com.wdiscute.echoes.blocks.crystal.ResonanceCrystalBlockEntity;
import com.wdiscute.echoes.blocks.prismablock.PrismaBlockEntity;
import com.wdiscute.echoes.blocks.prismastorage.PrismaStorageBlockEntity;
import com.wdiscute.echoes.blocks.floater.FloaterBlockEntity;
import com.wdiscute.echoes.blocks.marker.TimelessMarkerBlock;
import com.wdiscute.echoes.blocks.marker.TimelessMarkerBlockEntity;
import com.wdiscute.echoes.blocks.lantern.EmptySoulLanternBlockEntity;
import com.wdiscute.echoes.blocks.lantern.PrismaLanternBlockEntity;
import com.wdiscute.echoes.blocks.lantern.SculkLanternBlockEntity;
import com.wdiscute.echoes.blocks.pane.PrismaPaneBlockEntity;
import com.wdiscute.echoes.blocks.portal.PortalBlockEntity;
import com.wdiscute.echoes.blocks.anvil.GleemslateAnvilBlockEntity;
import com.wdiscute.echoes.wisps.WispLanternBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public interface ECBlockEntities
{
    DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Echoes.MOD_ID);

    Supplier<BlockEntityType<PortalBlockEntity>> PORTAL = BLOCK_ENTITIES.register("portal",
            () -> BlockEntityType.Builder.of(PortalBlockEntity::new, ECBlocks.PORTAL.get()).build(null));

    Supplier<BlockEntityType<TimelessMarkerBlockEntity>> TIMELESS_MARKER = BLOCK_ENTITIES.register("timeless_marker",
            () -> BlockEntityType.Builder.of(TimelessMarkerBlockEntity::new, ECBlocks.TIMELESS_MARKER.get()).build(null));

    Supplier<BlockEntityType<FloaterBlockEntity>> FLOATER = BLOCK_ENTITIES.register("floater",
            () -> BlockEntityType.Builder.of(FloaterBlockEntity::new, ECBlocks.FLOATER.get()).build(null));

    Supplier<BlockEntityType<PrismaPaneBlockEntity>> PRISMA_PANE = BLOCK_ENTITIES.register("prisma_pane",
            () -> BlockEntityType.Builder.of(PrismaPaneBlockEntity::new, ECBlocks.PRISMA_PANE.get(), ECBlocks.PRISMA_BARRIER.get()).build(null));

    Supplier<BlockEntityType<PrismaBlockEntity>> PRISMA_BLOCK = BLOCK_ENTITIES.register("prisma_block",
            () -> BlockEntityType.Builder.of(PrismaBlockEntity::new, ECBlocks.PRISMA_BLOCK.get(), ECBlocks.PRISMA_LAMP.get()).build(null));

    Supplier<BlockEntityType<PrismaLanternBlockEntity>> PRISMA_LANTERN = BLOCK_ENTITIES.register("prisma_lantern",
            () -> BlockEntityType.Builder.of(PrismaLanternBlockEntity::new, ECBlocks.PRISMA_LANTERN.get()).build(null));

    Supplier<BlockEntityType<SculkLanternBlockEntity>> SCULK_LANTERN = BLOCK_ENTITIES.register("sculk_lantern",
            () -> BlockEntityType.Builder.of(SculkLanternBlockEntity::new, ECBlocks.SCULK_LANTERN.get()).build(null));

    Supplier<BlockEntityType<EmptySoulLanternBlockEntity>> EMPTY_SOUL_LANTERN = BLOCK_ENTITIES.register("empty_soul_lantern",
            () -> BlockEntityType.Builder.of(EmptySoulLanternBlockEntity::new, ECBlocks.EMPTY_SOUL_LANTERN.get()).build(null));

    Supplier<BlockEntityType<GleemslateAnvilBlockEntity>> GLEEMSLATE_ANVIL = BLOCK_ENTITIES.register("gleemslate_anvil",
            () -> BlockEntityType.Builder.of(GleemslateAnvilBlockEntity::new, ECBlocks.GLEEMSLATE_ANVIL.get()).build(null));

    Supplier<BlockEntityType<CasketBlockEntity>> CASKET = BLOCK_ENTITIES.register("casket",
            () -> BlockEntityType.Builder.of(CasketBlockEntity::new, ECBlocks.CASKET.get()).build(null));

    Supplier<BlockEntityType<PrismaStorageBlockEntity>> PRISMA_STORAGE = BLOCK_ENTITIES.register("prisma_storage",
            () -> BlockEntityType.Builder.of(PrismaStorageBlockEntity::new, ECBlocks.PRISMA_STORAGE.get()).build(null));

    Supplier<BlockEntityType<ResonanceCrystalBlockEntity>> RESONANCE_CRYSTAL = BLOCK_ENTITIES.register("resonance_crystal",
            () -> BlockEntityType.Builder.of(ResonanceCrystalBlockEntity::new, ECBlocks.RESONANCE_CRYSTAL.get()).build(null));

    Supplier<BlockEntityType<WispLanternBlockEntity>> WISP_LANTERN = BLOCK_ENTITIES.register("wisp_lantern",
            () -> BlockEntityType.Builder.of(WispLanternBlockEntity::new, ECBlocks.WISP_LANTERN.get()).build(null));

    static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
