package com.wdiscute.echoes.compat.jei;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.compat.BlacksmithDisplay;
import com.wdiscute.echoes.compat.BlacksmithLayout;
import com.wdiscute.echoes.compat.PortalFeedingDisplay;
import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.echoes.registry.ECDataEntries;
import com.wdiscute.echoes.registry.ECItems;
import com.wdiscute.echoes.timeless.TimelessLootEntry;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public class ECJeiPlugin implements IModPlugin
{
    public static final RecipeType<TimelessLootDisplay> TIMELESS_LOOT =
            RecipeType.create(Echoes.MOD_ID, "timeless_loot", TimelessLootDisplay.class);

    public static final RecipeType<TimelessLootDisplay> CHEST_LOOT =
            RecipeType.create(Echoes.MOD_ID, "chest_loot", TimelessLootDisplay.class);

    public static final RecipeType<BlacksmithDisplay> FORGING =
            RecipeType.create(Echoes.MOD_ID, "forging", BlacksmithDisplay.class);

    public static final RecipeType<BlacksmithDisplay> TEMPERING =
            RecipeType.create(Echoes.MOD_ID, "tempering", BlacksmithDisplay.class);

    public static final RecipeType<PortalFeedingDisplay> PORTAL_FEEDING =
            RecipeType.create(Echoes.MOD_ID, "portal_feeding", PortalFeedingDisplay.class);

    private static IJeiRuntime runtime;

    private static List<TimelessLootEntry> shownTimelessLootSource;
    private static List<TimelessLootEntry> shownChestLootSource;
    private static List<TimelessLootDisplay> shownTimelessLoot = new ArrayList<>();
    private static List<TimelessLootDisplay> shownChestLoot = new ArrayList<>();
    private static List<PortalFeedingDisplay> shownFeeding = new ArrayList<>();

    //portal feeding values synced from the server after jei loaded
    private static volatile boolean feedingSynced;

    public ECJeiPlugin()
    {
        NeoForge.EVENT_BUS.addListener(ECJeiPlugin::onClientTick);
        NeoForge.EVENT_BUS.addListener(ECJeiPlugin::onDataMapsUpdated);
    }

    @Override
    public ResourceLocation getPluginUid()
    {
        return Echoes.rl("jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration)
    {
        var guiHelper = registration.getJeiHelpers().getGuiHelper();

        registration.addRecipeCategories(
                new TimelessLootCategory(TIMELESS_LOOT, Component.translatable("emi.category.echoes.timeless_loot"),
                        guiHelper.createDrawableItemLike(ECBlocks.PORTAL), () -> shownTimelessLoot),
                new TimelessLootCategory(CHEST_LOOT, Component.translatable("emi.category.echoes.chest_loot"),
                        guiHelper.createDrawableItemLike(ECBlocks.CASKET.get()), () -> shownChestLoot),
                new BlacksmithCategory(FORGING, Component.translatable("emi.category.echoes.forging"),
                        guiHelper.createDrawableItemLike(ECBlocks.GLEEMSLATE_ANVIL.get()),
                        BlacksmithLayout.of(false, BlacksmithDisplay.getForging())),
                new BlacksmithCategory(TEMPERING, Component.translatable("emi.category.echoes.tempering"),
                        guiHelper.createDrawableItemLike(ECBlocks.GLEEMSLATE_ANVIL.get()),
                        BlacksmithLayout.of(true, BlacksmithDisplay.getTempering())),
                new PortalFeedingCategory(PORTAL_FEEDING, Component.translatable("emi.category.echoes.portal_feeding"),
                        guiHelper.createDrawableItemLike(ECBlocks.PORTAL))
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration)
    {
        shownTimelessLootSource = ECDataEntries.TIMELESS_LOOT.get();
        shownChestLootSource = ECDataEntries.CHEST_LOOT.get();
        shownTimelessLoot = toDisplays(shownTimelessLootSource, false);
        shownChestLoot = toDisplays(shownChestLootSource, true);

        registration.addRecipes(TIMELESS_LOOT, shownTimelessLoot);
        registration.addRecipes(CHEST_LOOT, shownChestLoot);

        //blacksmith entries are a synced registry, so they're already here when jei loads
        registration.addRecipes(FORGING, BlacksmithDisplay.getForging());
        registration.addRecipes(TEMPERING, BlacksmithDisplay.getTempering());

        shownFeeding = PortalFeedingDisplay.getAll();
        registration.addRecipes(PORTAL_FEEDING, shownFeeding);

        registration.addIngredientInfo(ECItems.SCULK_SPAWN.get(),
                Component.translatable("echoes.jei.sculk_spawn_info"));

        registration.addIngredientInfo(ECBlocks.PORTAL.get(),
                Component.translatable("echoes.jei.portal_info.1"),
                Component.translatable("echoes.jei.portal_info.2"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration)
    {
        //checking uses of the portal shows every loot entry
        registration.addRecipeCatalyst(ECBlocks.PORTAL.get(), TIMELESS_LOOT, CHEST_LOOT, PORTAL_FEEDING);
        registration.addRecipeCatalyst(ECBlocks.GLEEMSLATE_ANVIL.get(), FORGING, TEMPERING);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime)
    {
        runtime = jeiRuntime;
    }

    @Override
    public void onRuntimeUnavailable()
    {
        runtime = null;
    }

    private static void onClientTick(ClientTickEvent.Post event)
    {
        if (runtime == null) return;

        IRecipeManager recipeManager = runtime.getRecipeManager();

        List<TimelessLootEntry> timelessLoot = ECDataEntries.TIMELESS_LOOT.get();
        if (timelessLoot != shownTimelessLootSource)
        {
            shownTimelessLootSource = timelessLoot;
            shownTimelessLoot = replaceRecipes(recipeManager, TIMELESS_LOOT, shownTimelessLoot, toDisplays(timelessLoot, false));
        }

        List<TimelessLootEntry> chestLoot = ECDataEntries.CHEST_LOOT.get();
        if (chestLoot != shownChestLootSource)
        {
            shownChestLootSource = chestLoot;
            shownChestLoot = replaceRecipes(recipeManager, CHEST_LOOT, shownChestLoot, toDisplays(chestLoot, true));
        }

        if (feedingSynced)
        {
            feedingSynced = false;
            shownFeeding = replaceRecipes(recipeManager, PORTAL_FEEDING, shownFeeding, PortalFeedingDisplay.getAll());
        }
    }

    private static void onDataMapsUpdated(DataMapsUpdatedEvent event)
    {
        if (event.getCause() == DataMapsUpdatedEvent.UpdateCause.CLIENT_SYNC)
            event.ifRegistry(Registries.ITEM, o -> feedingSynced = true);
    }

    private static <T> List<T> replaceRecipes(IRecipeManager recipeManager, RecipeType<T> type, List<T> old, List<T> fresh)
    {
        if (!old.isEmpty())
            recipeManager.hideRecipes(type, old);

        if (!fresh.isEmpty())
            recipeManager.addRecipes(type, fresh);

        return fresh;
    }

    private static List<TimelessLootDisplay> toDisplays(@Nullable List<TimelessLootEntry> entries, boolean isChest)
    {
        List<TimelessLootDisplay> displays = new ArrayList<>();
        if (entries == null) return displays;

        for (TimelessLootEntry entry : entries)
        {
            //skip entries pointing at items from missing mods
            if (entry.stack().isEmpty())
                continue;

            displays.add(new TimelessLootDisplay(entry, isChest));
        }

        return displays;
    }
}
