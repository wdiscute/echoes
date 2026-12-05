package com.wdiscute.echoes.compat.emi;

import com.wdiscute.echoes.compat.BlacksmithDisplay;
import com.wdiscute.echoes.compat.BlacksmithLayout;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class BlacksmithEmiRecipe implements EmiRecipe
{
    private final EmiRecipeCategory category;
    private final ResourceLocation id;
    private final BlacksmithDisplay display;
    private final List<EmiIngredient> inputs = new ArrayList<>();
    private final List<EmiStack> cost = new ArrayList<>();
    private final EmiStack output;

    //sized to this recipe's own cost list and counts
    private final BlacksmithLayout layout;

    public BlacksmithEmiRecipe(EmiRecipeCategory category, ResourceLocation id, BlacksmithDisplay display)
    {
        this.category = category;
        this.id = id;
        this.display = display;
        this.output = EmiStack.of(display.output);
        this.layout = BlacksmithLayout.of(display);

        for (ItemStack stack : display.cost)
            cost.add(EmiStack.of(stack));

        if (display.upgradeFrom != null)
            inputs.add(EmiStack.of(display.upgradeFrom));
        inputs.addAll(cost);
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
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs()
    {
        return List.of(output);
    }

    @Override
    public int getDisplayWidth()
    {
        return layout.width;
    }

    @Override
    public int getDisplayHeight()
    {
        return layout.height;
    }

    @Override
    public void addWidgets(WidgetHolder widgets)
    {
        if (display.upgradeFrom != null)
        {
            widgets.addSlot(EmiStack.of(display.upgradeFrom), layout.upgradeFromX, layout.centerY);
            widgets.addTexture(EmiTexture.PLUS, layout.plusX, (layout.height - BlacksmithLayout.PLUS_SIZE) / 2);
        }

        for (int i = 0; i < cost.size(); i++)
            widgets.addSlot(cost.get(i), layout.getCostX(i), layout.getCostY(i));

        widgets.addTexture(EmiTexture.EMPTY_ARROW, layout.arrowX, (layout.height - BlacksmithLayout.ARROW_HEIGHT) / 2);

        widgets.addSlot(output, layout.outputX, layout.centerY)
                .recipeContext(this)
                .appendTooltip(Component.translatable(display.rarity.toTranslationKeySimple()).withStyle(ChatFormatting.GRAY));
    }
}
