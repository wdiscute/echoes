package com.wdiscute.echoes.compat.emi;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.compat.LootLayout;
import com.wdiscute.echoes.compat.PortalFeedingDisplay;
import com.wdiscute.echoes.registry.ECBlocks;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public class PortalFeedingEmiRecipe implements EmiRecipe
{
    private final EmiRecipeCategory category;
    private final PortalFeedingDisplay display;
    private final EmiStack input;
    private final EmiStack portal = EmiStack.of(ECBlocks.PORTAL.get());

    public PortalFeedingEmiRecipe(EmiRecipeCategory category, PortalFeedingDisplay display)
    {
        this.category = category;
        this.display = display;
        this.input = EmiStack.of(display.stack);
    }

    @Override
    public EmiRecipeCategory getCategory()
    {
        return category;
    }

    @Override
    public ResourceLocation getId()
    {
        return Echoes.rl("/portal_feeding/" + display.id.getNamespace() + "/" + display.id.getPath());
    }

    @Override
    public List<EmiIngredient> getInputs()
    {
        return List.of(input);
    }

    @Override
    public List<EmiIngredient> getCatalysts()
    {
        return List.of(portal);
    }

    @Override
    public List<EmiStack> getOutputs()
    {
        return List.of();
    }

    @Override
    public int getDisplayWidth()
    {
        return PortalFeedingDisplay.WIDTH;
    }

    @Override
    public int getDisplayHeight()
    {
        return PortalFeedingDisplay.HEIGHT;
    }

    @Override
    public boolean supportsRecipeTree()
    {
        return false;
    }

    @Override
    public void addWidgets(WidgetHolder widgets)
    {
        widgets.addSlot(input, 0, 0);

        //portal on the right
        widgets.addSlot(portal, PortalFeedingDisplay.WIDTH - 18, 0).catalyst(true);

        //time taken off next to the slot
        for (int i = 0; i < display.lines.size(); i++)
            widgets.addText(display.lines.get(i), 22, 1 + LootLayout.LINE_HEIGHT * i, LootLayout.TEXT_COLOR, false);
    }
}
