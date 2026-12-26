package com.wdiscute.echoes.compat.emi;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.compat.BlacksmithDisplay;
import com.wdiscute.echoes.compat.PortalFeedingDisplay;
import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.echoes.registry.ECDataEntries;
import com.wdiscute.echoes.registry.ECItems;
import com.wdiscute.echoes.timeless.TimelessLootEntry;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

@EmiEntrypoint
public class ECEmiPlugin implements EmiPlugin
{
    public static final EmiRecipeCategory TIMELESS_LOOT =
            new EmiRecipeCategory(Echoes.rl("timeless_loot"), EmiStack.of(ECBlocks.PORTAL.get()));

    public static final EmiRecipeCategory CHEST_LOOT =
            new EmiRecipeCategory(Echoes.rl("chest_loot"), EmiStack.of(ECBlocks.CASKET.get()));

    public static final EmiRecipeCategory FORGING =
            new EmiRecipeCategory(Echoes.rl("forging"), EmiStack.of(ECBlocks.GLEEMSLATE_ANVIL.get()));

    public static final EmiRecipeCategory TEMPERING =
            new EmiRecipeCategory(Echoes.rl("tempering"), EmiStack.of(ECBlocks.GLEEMSLATE_ANVIL.get()));

    public static final EmiRecipeCategory PORTAL_FEEDING =
            new EmiRecipeCategory(Echoes.rl("portal_feeding"), EmiStack.of(ECBlocks.PORTAL.get()));

    private static boolean listenerRegistered;

    //lists emi last loaded, compared by identity to catch the data entry resync
    private static volatile List<TimelessLootEntry> loadedTimelessLoot;
    private static volatile List<TimelessLootEntry> loadedChestLoot;

    //portal feeding values synced from the server after emi loaded
    private static volatile boolean feedingSynced;

    @Override
    public void register(EmiRegistry registry)
    {
        //loot entries are synced after emi has already loaded on dedicated servers, so watch for changes
        if (!listenerRegistered)
        {
            listenerRegistered = true;
            NeoForge.EVENT_BUS.addListener(ECEmiPlugin::onClientTick);
            NeoForge.EVENT_BUS.addListener(ECEmiPlugin::onDataMapsUpdated);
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

        //forging and tempering, both done at the gleemslate anvil
        registry.addCategory(FORGING);
        registry.addCategory(TEMPERING);
        registry.addWorkstation(FORGING, EmiStack.of(ECBlocks.GLEEMSLATE_ANVIL.get()));
        registry.addWorkstation(TEMPERING, EmiStack.of(ECBlocks.GLEEMSLATE_ANVIL.get()));

        for (BlacksmithDisplay forge : BlacksmithDisplay.getForging())
            registry.addRecipe(new BlacksmithEmiRecipe(FORGING,
                    Echoes.rl("/forging/" + forge.entryId.getNamespace() + "/" + forge.entryId.getPath()), forge));

        for (BlacksmithDisplay temper : BlacksmithDisplay.getTempering())
            registry.addRecipe(new BlacksmithEmiRecipe(TEMPERING,
                    Echoes.rl("/tempering/" + temper.entryId.getNamespace() + "/" + temper.entryId.getPath() + "/" + temper.rarity.getSerializedName()), temper));

        //feeding the portal
        registry.addCategory(PORTAL_FEEDING);
        registry.addWorkstation(PORTAL_FEEDING, portal);

        for (PortalFeedingDisplay feeding : PortalFeedingDisplay.getAll())
            registry.addRecipe(new PortalFeedingEmiRecipe(PORTAL_FEEDING, feeding));

        registry.addRecipe(new EmiInfoRecipe(List.of(EmiStack.of(ECItems.SCULK_SPAWN.get())),
                List.of(Component.translatable("echoes.jei.sculk_spawn_info")),
                Echoes.rl("/info/sculk_spawn")));

        registry.addRecipe(new EmiInfoRecipe(List.of(portal),
                List.of(Component.translatable("echoes.jei.portal_info.1"),
                        Component.translatable("echoes.jei.portal_info.2")),
                Echoes.rl("/info/portal")));
    }

    private static void addLootRecipes(EmiRegistry registry, EmiRecipeCategory category, String name, @Nullable List<TimelessLootEntry> entries)
    {
        if (entries == null) return;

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
        if (feedingSynced)
        {
            feedingSynced = false;
            reloadEmi();
            return;
        }

        if (loadedTimelessLoot == null) return;

        if (ECDataEntries.TIMELESS_LOOT.get() == loadedTimelessLoot && ECDataEntries.CHEST_LOOT.get() == loadedChestLoot)
            return;

        //stop checking until emi has registered the new lists
        loadedTimelessLoot = null;
        reloadEmi();
    }

    private static void onDataMapsUpdated(DataMapsUpdatedEvent event)
    {
        if (event.getCause() == DataMapsUpdatedEvent.UpdateCause.CLIENT_SYNC)
            event.ifRegistry(Registries.ITEM, o -> feedingSynced = true);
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
