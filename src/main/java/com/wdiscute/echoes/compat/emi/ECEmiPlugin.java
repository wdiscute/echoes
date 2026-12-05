package com.wdiscute.echoes.compat.emi;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.compat.BlacksmithDisplay;
import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.echoes.registry.ECDataEntries;
import com.wdiscute.echoes.timeless.TimelessLootEntry;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

@EmiEntrypoint
public class ECEmiPlugin implements EmiPlugin
{
    public static final EmiRecipeCategory TIMELESS_LOOT =
            new EmiRecipeCategory(Echoes.rl("timeless_loot"), EmiStack.of(ECBlocks.PORTAL.get()));

    public static final EmiRecipeCategory CHEST_LOOT =
            new EmiRecipeCategory(Echoes.rl("chest_loot"), EmiStack.of(ECBlocks.CASKET.get()));

    public static final EmiRecipeCategory BLACKSMITH_TRADE =
            new EmiRecipeCategory(Echoes.rl("blacksmith_trade"), EmiStack.of(ECBlocks.DISPLAY.get()));

    public static final EmiRecipeCategory BLACKSMITH_UPGRADE =
            new EmiRecipeCategory(Echoes.rl("blacksmith_upgrade"), EmiStack.of(ECBlocks.UPGRADER.get()));

    private static boolean listenerRegistered;

    //lists emi last loaded, compared by identity to catch the data entry resync
    private static volatile List<TimelessLootEntry> loadedTimelessLoot;
    private static volatile List<TimelessLootEntry> loadedChestLoot;

    @Override
    public void register(EmiRegistry registry)
    {
        //loot entries are synced after emi has already loaded on dedicated servers, so watch for changes
        if (!listenerRegistered)
        {
            listenerRegistered = true;
            NeoForge.EVENT_BUS.addListener(ECEmiPlugin::onClientTick);
        }

        EmiStack portal = EmiStack.of(ECBlocks.PORTAL.get());

        registry.addCategory(TIMELESS_LOOT);
        registry.addCategory(CHEST_LOOT);

        //checking uses of the portal shows every loot entry
        registry.addWorkstation(TIMELESS_LOOT, portal);
        registry.addWorkstation(CHEST_LOOT, portal);

        loadedTimelessLoot = ECDataEntries.TIMELESS_LOOT.get();
        loadedChestLoot = ECDataEntries.CHEST_LOOT.get();
        addLootRecipes(registry, TIMELESS_LOOT, "timeless_loot", loadedTimelessLoot);
        addLootRecipes(registry, CHEST_LOOT, "chest_loot", loadedChestLoot);

        //blacksmith trades bought at the display, upgrades done at the upgrader
        registry.addCategory(BLACKSMITH_TRADE);
        registry.addCategory(BLACKSMITH_UPGRADE);
        registry.addWorkstation(BLACKSMITH_TRADE, EmiStack.of(ECBlocks.DISPLAY.get()));
        registry.addWorkstation(BLACKSMITH_UPGRADE, EmiStack.of(ECBlocks.UPGRADER.get()));

        for (BlacksmithDisplay trade : BlacksmithDisplay.getTrades())
            registry.addRecipe(new BlacksmithEmiRecipe(BLACKSMITH_TRADE,
                    Echoes.rl("/blacksmith_trade/" + trade.tradeId.getNamespace() + "/" + trade.tradeId.getPath()), trade));

        for (BlacksmithDisplay upgrade : BlacksmithDisplay.getUpgrades())
            registry.addRecipe(new BlacksmithEmiRecipe(BLACKSMITH_UPGRADE,
                    Echoes.rl("/blacksmith_upgrade/" + upgrade.tradeId.getNamespace() + "/" + upgrade.tradeId.getPath() + "/" + upgrade.rarity.getSerializedName()), upgrade));

        registry.addRecipe(new EmiInfoRecipe(List.of(portal),
                List.of(Component.translatable("echoes.jei.portal_info.1"),
                        Component.translatable("echoes.jei.portal_info.2")),
                Echoes.rl("/info/portal")));
    }

    private static void addLootRecipes(EmiRegistry registry, EmiRecipeCategory category, String name, List<TimelessLootEntry> entries)
    {
        for (int i = 0; i < entries.size(); i++)
        {
            TimelessLootEntry entry = entries.get(i);

            //skip entries pointing at items from missing mods
            if (entry.stack().isEmpty())
                continue;

            registry.addRecipe(new TimelessLootEmiRecipe(category, Echoes.rl("/" + name + "/" + i), entry));
        }
    }

    private static void onClientTick(ClientTickEvent.Post event)
    {
        if (loadedTimelessLoot == null) return;

        if (ECDataEntries.TIMELESS_LOOT.get() == loadedTimelessLoot && ECDataEntries.CHEST_LOOT.get() == loadedChestLoot)
            return;

        //stop checking until emi has registered the new lists
        loadedTimelessLoot = null;
        reloadEmi();
    }

    //emi has no api to reload, so call its reload manager directly
    private static void reloadEmi()
    {
        try
        {
            Class.forName("dev.emi.emi.runtime.EmiReloadManager").getMethod("reload").invoke(null);
        }
        catch (Exception e)
        {
            Echoes.LOGGER.error("Failed to reload EMI after timeless loot synced", e);
        }
    }
}
