package com.wdiscute.echoes;

import com.mojang.logging.LogUtils;
import com.wdiscute.echoes.anomaly.Anomaly;
import com.wdiscute.echoes.damage.EchoDamageType;
import com.wdiscute.echoes.forgeunlocks.ForgeUnlock;
import com.wdiscute.echoes.registry.*;
import com.wdiscute.echoes.restrictions.Restriction;
import com.wdiscute.echoes.swappers.Swapper;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.TimelessProcessor;
import com.wdiscute.echoes.timeless.type.TimelessType;
import com.wdiscute.echoes.upgrades.BlacksmithEntry;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.utils.Utils;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.RegistryBuilder;
import org.slf4j.Logger;

import java.text.DecimalFormat;

@Mod(Echoes.MOD_ID)
public class Echoes
{
    public static final String MOD_ID = "echoes";
    public static final DecimalFormat FORMAT = new DecimalFormat("#.##");
    public static final ResourceLocation MISSINGNO = Echoes.rl("missingno");
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final ResourceKey<Level> TIMELESS = ResourceKey.create(Registries.DIMENSION, rl("timeless"));

    //dimension players build levels in
    public static final ResourceKey<Level> BUILDER = ResourceKey.create(Registries.DIMENSION, rl("builder"));

    public static final ResourceKey<Registry<Perk>> PERK =
            ResourceKey.createRegistryKey(Echoes.rl("perk"));

    public static final ResourceKey<Registry<Anomaly>> ANOMALY =
            ResourceKey.createRegistryKey(Echoes.rl("anomaly"));

    public static final ResourceKey<Registry<Swapper>> SWAPPER =
            ResourceKey.createRegistryKey(Echoes.rl("swapper"));

    public static final ResourceKey<Registry<Restriction>> RESTRICTION =
            ResourceKey.createRegistryKey(Echoes.rl("restriction"));

    public static final ResourceKey<Registry<TimelessType>> TIMELESS_TYPE =
            ResourceKey.createRegistryKey(Echoes.rl("timeless_type"));

    public static final ResourceKey<Registry<ForgeUnlock>> FORGE_UNLOCK =
            ResourceKey.createRegistryKey(Echoes.rl("forge_unlock"));

    //registry
    public static final Registry<Perk> PERK_REGISTRY = new RegistryBuilder<>(PERK)
            .sync(true)
            .defaultKey(Echoes.rl("empty"))
            .create();

    public static final Registry<Swapper> SWAPPER_REGISTRY = new RegistryBuilder<>(SWAPPER)
            .sync(true)
            .defaultKey(Echoes.rl("empty"))
            .create();

    public static final Registry<Anomaly> ANOMALY_REGISTRY = new RegistryBuilder<>(ANOMALY)
            .sync(true)
            .defaultKey(Echoes.rl("empty"))
            .create();

    public static final Registry<Restriction> RESTRICTION_REGISTRY = new RegistryBuilder<>(RESTRICTION)
            .sync(true)
            .defaultKey(Echoes.rl("empty"))
            .create();

    public static final Registry<TimelessType> TIMELESS_TYPE_REGISTRY = new RegistryBuilder<>(TIMELESS_TYPE)
            .sync(true)
            .defaultKey(Echoes.rl("default"))
            .create();

    public static final Registry<ForgeUnlock> FORGE_UNLOCK_REGISTRY = new RegistryBuilder<>(FORGE_UNLOCK)
            .sync(true)
            .defaultKey(Echoes.rl("blueprint"))
            .create();

    //resource keys
    public static final ResourceKey<Registry<BlacksmithEntry>> BLACKSMITH_ENTRY_KEY =
            ResourceKey.createRegistryKey(Echoes.rl("blacksmith_entry"));

    public static final ResourceKey<Registry<EchoDamageType>> DAMAGE_TYPE_KEY =
            ResourceKey.createRegistryKey(Echoes.rl("damage_type"));

    public static ResourceLocation rl(String path)
    {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public Echoes(IEventBus modEventBus, ModContainer modContainer)
    {
        ECItems.register(modEventBus);
        ECBlocks.register(modEventBus);
        ECBlockEntities.register(modEventBus);
        ECMenus.register(modEventBus);
        ECEntities.register(modEventBus);
        ECArmorMaterials.register(modEventBus);
        ECAOEs.register(modEventBus);
        ECDataComponents.register(modEventBus);
        ECDataAttachments.register(modEventBus);
        ECDataEntries.register(modEventBus);
        ECEntityDataSerializers.register(modEventBus);
        ECPerks.register(modEventBus);
        ECCreativeModeTabs.register(modEventBus);
        ECParticles.register(modEventBus);
        ECInventorySwappers.register(modEventBus);
        ECRestrictions.register(modEventBus);
        ECForgeUnlocks.register(modEventBus);
        ECTimelessTypes.register(modEventBus);
        ECTriggers.register(modEventBus);
        ECStats.register(modEventBus);
        ECDataMaps.register(modEventBus);
        ECSounds.register(modEventBus);
        ECMobEffects.register(modEventBus);

        TimelessProcessor.addDefaultProcessors();

        modContainer.registerConfig(ModConfig.Type.SERVER, ECConfig.SPEC_SERVER);
        modContainer.registerConfig(ModConfig.Type.CLIENT, ECConfig.SPEC_CLIENT);
        Utils.registerConfigScreen(0xff005249);
    }

}
