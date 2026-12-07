package com.wdiscute.echoes.compat.emi;

import com.wdiscute.echoes.compat.LootLayout;
import com.wdiscute.echoes.timeless.TimelessLootEntry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

public class TimelessLootEmiRecipe implements EmiRecipe
{
    private final EmiRecipeCategory category;
    private final ResourceLocation id;
    private final TimelessLootEntry entry;
    private final EmiStack output;

    //restrictions wrapped to the recipe width, the recipe grows to fit them
    private final List<FormattedCharSequence> restrictionLines;

    public TimelessLootEmiRecipe(EmiRecipeCategory category, ResourceLocation id, TimelessLootEntry entry)
    {
        this.category = category;
        this.id = id;
        this.entry = entry;
        this.output = EmiStack.of(entry.stack().toStack());
        this.restrictionLines = LootLayout.wrapRestrictions(entry);
    }

    @Override
    public EmiRecipeCategory getCategory()
    {
        return category;
    }

    @Override
    public ResourceLocation getId()
    {
        return id;
    }

    @Override
    public List<EmiIngredient> getInputs()
    {
        return List.of();
    }

    @Override
    public List<EmiStack> getOutputs()
    {
        return List.of(output);
    }

    @Override
    public int getDisplayWidth()
    {
        return LootLayout.WIDTH;
    }

    @Override
    public int getDisplayHeight()
    {
        return LootLayout.getHeight(restrictionLines.size());
    }

    @Override
    public boolean supportsRecipeTree()
    {
        return false;
    }

    @Override
    public void addWidgets(WidgetHolder widgets)
    {
        widgets.addSlot(output, 0, 0).recipeContext(this);

        //weight and timeless chance next to the slot
        widgets.addText(Component.translatable("echoes.jei.weight", entry.weight()), 22, 1, LootLayout.TEXT_COLOR, false);
        widgets.addText(Component.translatable("echoes.jei.timeless_chance", Math.round(entry.timelessChance() * 100)), 22, 11, LootLayout.SUBTLE_COLOR, false);

        if (restrictionLines.isEmpty())
        {
            widgets.addText(Component.translatable("echoes.jei.no_restrictions"), 0, LootLayout.RESTRICTIONS_Y, LootLayout.SUBTLE_COLOR, false);
            return;
        }

        widgets.addText(Component.translatable("echoes.jei.restrictions"), 0, LootLayout.RESTRICTIONS_Y, LootLayout.TEXT_COLOR, false);

        for (int i = 0; i < restrictionLines.size(); i++)
            widgets.addText(restrictionLines.get(i), LootLayout.INDENT, LootLayout.RESTRICTIONS_Y + LootLayout.LINE_HEIGHT * (i + 1), LootLayout.TEXT_COLOR, false);
    }
}
