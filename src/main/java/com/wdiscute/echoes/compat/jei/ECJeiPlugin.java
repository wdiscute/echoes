package com.wdiscute.echoes.compat.jei;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.compat.BlacksmithDisplay;
import com.wdiscute.echoes.compat.BlacksmithLayout;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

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

    public static final RecipeType<BlacksmithDisplay> BLACKSMITH_TRADE =
            RecipeType.create(Echoes.MOD_ID, "blacksmith_trade", BlacksmithDisplay.class);

    public static final RecipeType<BlacksmithDisplay> BLACKSMITH_UPGRADE =
            RecipeType.create(Echoes.MOD_ID, "blacksmith_upgrade", BlacksmithDisplay.class);

    private static IJeiRuntime runtime;

    private static List<TimelessLootEntry> shownTimelessLootSource;
    private static List<TimelessLootEntry> shownChestLootSource;
    private static List<TimelessLootDisplay> shownTimelessLoot = new ArrayList<>();
    private static List<TimelessLootDisplay> shownChestLoot = new ArrayList<>();

    public ECJeiPlugin()
    {
        NeoForge.EVENT_BUS.addListener(ECJeiPlugin::onClientTick);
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
                new BlacksmithCategory(BLACKSMITH_TRADE, Component.translatable("emi.category.echoes.blacksmith_trade"),
                        guiHelper.createDrawableItemLike(ECBlocks.DISPLAY.get()),
                        BlacksmithLayout.of(false, BlacksmithDisplay.getTrades())),
                new BlacksmithCategory(BLACKSMITH_UPGRADE, Component.translatable("emi.category.echoes.blacksmith_upgrade"),
                        guiHelper.createDrawableItemLike(ECBlocks.UPGRADER.get()),
                        BlacksmithLayout.of(true, BlacksmithDisplay.getUpgrades()))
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

        //trades are a synced registry, so they're already here when jei loads
        registration.addRecipes(BLACKSMITH_TRADE, BlacksmithDisplay.getTrades());
        registration.addRecipes(BLACKSMITH_UPGRADE, BlacksmithDisplay.getUpgrades());

        registration.addIngredientInfo(ECBlocks.PORTAL.get(),
                Component.translatable("echoes.jei.portal_info.1"),
                Component.translatable("echoes.jei.portal_info.2"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration)
    {
        //checking uses of the portal shows every loot entry
        registration.addRecipeCatalyst(ECBlocks.PORTAL.get(), TIMELESS_LOOT, CHEST_LOOT);
        registration.addRecipeCatalyst(ECBlocks.DISPLAY.get(), BLACKSMITH_TRADE);
        registration.addRecipeCatalyst(ECBlocks.UPGRADER.get(), BLACKSMITH_UPGRADE);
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
    }

    private static List<TimelessLootDisplay> replaceRecipes(IRecipeManager recipeManager, RecipeType<TimelessLootDisplay> type,
                                                            List<TimelessLootDisplay> old, List<TimelessLootDisplay> fresh)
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
