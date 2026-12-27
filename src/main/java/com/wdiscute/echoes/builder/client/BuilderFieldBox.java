package com.wdiscute.echoes.builder.client;

import com.wdiscute.echoes.builder.BuilderField;
import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

public class BuilderFieldBox extends BuilderTextBox
{
    final BuilderField<?> field;
    //last text sent
    String saved;
    //preview of the id
    ItemStack stack = ItemStack.EMPTY;
    //full id that tab fills in
    @Nullable String suggestedId = null;

    public BuilderFieldBox(Font font, int x, int y, int w, BuilderField<?> field)
    {
        super(font, x + getIconW(field), y, w - getIconW(field), Component.empty());
        this.field = field;
        setMaxLength(field.maxLength());
        setFilter(o -> o.matches(field.allowed()));
        setResponder(this::onTyped);
        setValue(field.value());
        moveCursorToStart(false);
        saved = getValue();
    }

    //room for the preview
    private static int getIconW(BuilderField<?> field)
    {
        if (field.registry() == Registries.ITEM) return 20;
        if (field.registry() == Registries.BLOCK) return 20;
        if (field.registry() == Registries.ADVANCEMENT) return 20;
        return 0;
    }

    //every advancement in singleplayer, only the visible ones on servers
    private static Collection<AdvancementHolder> getAdvancements()
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSingleplayerServer() != null) return mc.getSingleplayerServer().getAdvancements().getAllAdvancements();
        return mc.getConnection().getAdvancements().getTree().nodes().stream().map(AdvancementNode::holder).toList();
    }

    //ids that can be typed
    private Collection<ResourceLocation> getIds()
    {
        if (field.registry() == null) return List.of();
        if (field.registry() == Registries.ADVANCEMENT) return getAdvancements().stream().map(AdvancementHolder::id).toList();

        Registry<?> registry = BuiltInRegistries.REGISTRY.get(field.registry().location());
        return registry == null ? List.of() : registry.keySet();
    }

    private ItemStack getStack(ResourceLocation id)
    {
        if (field.registry() == Registries.ITEM) return new ItemStack(BuiltInRegistries.ITEM.get(id));
        if (field.registry() == Registries.BLOCK) return new ItemStack(BuiltInRegistries.BLOCK.get(id));

        if (field.registry() == Registries.ADVANCEMENT)
            for (AdvancementHolder holder : getAdvancements())
                if (holder.id().equals(id)) return holder.value().display().map(DisplayInfo::getIcon).orElse(ItemStack.EMPTY);

        return ItemStack.EMPTY;
    }

    private void onTyped(String text)
    {
        if (field.registry() == null) return;

        //preview
        ResourceLocation id = ResourceLocation.tryParse(text);
        stack = id == null ? ItemStack.EMPTY : getStack(id);

        suggestedId = null;
        setSuggestion(null);
        if (!isFocused()) return;
        if (text.isEmpty()) return;

        //shortest id that starts with the text, the namespace can be skipped
        String typed = text.toLowerCase(Locale.ROOT);
        String shortest = null;
        for (ResourceLocation rl : getIds())
        {
            String name = typed.contains(":") ? rl.toString() : rl.getPath();
            if (name.startsWith(typed) && (shortest == null || name.length() < shortest.length()))
            {
                shortest = name;
                suggestedId = rl.toString();
            }
        }

        //rest of the id, cut at the end of the box
        if (shortest != null)
        {
            Font font = Minecraft.getInstance().font;
            setSuggestion(font.plainSubstrByWidth(shortest.substring(typed.length()), Math.max(0, getWidth() - font.width(text))));
        }
    }

    private boolean isValid()
    {
        return field.setter().apply(getValue()) != null;
    }

    public boolean isChanged()
    {
        return !getValue().equals(saved) && isValid();
    }

    @Override
    public void setFocused(boolean focused)
    {
        super.setFocused(focused);

        //back to the last text when it can't be used
        if (!focused && !isValid())
            setValue(saved);
        else
            onTyped(getValue());
    }

    //tab fills in the suggestion
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers)
    {
        if (keyCode == GLFW.GLFW_KEY_TAB && canConsumeInput() && suggestedId != null && !suggestedId.equals(getValue()))
        {
            setValue(suggestedId);
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick)
    {
        //label
        int iconW = getIconW(field);
        ScreenUtils.text(guiGraphics, Minecraft.getInstance().font, Component.translatable(field.translationKey()), getX() - 3 - iconW, getY() - 16, ConfigScreen.TEXT_DIM, false, getWidth() + 6 + iconW);

        //preview
        if (iconW > 0)
        {
            ConfigScreen.rect(guiGraphics, getX() - 25, getY() - 5, 18, 18, ConfigScreen.FIELD);
            ScreenUtils.item(guiGraphics, stack, getX() - 24, getY() - 4);
        }

        //red when it can't be used
        setTextColor(isValid() ? ConfigScreen.TEXT : ConfigScreen.ERROR);
        super.renderWidget(guiGraphics, mouseX, mouseY, partialTick);
    }
}
