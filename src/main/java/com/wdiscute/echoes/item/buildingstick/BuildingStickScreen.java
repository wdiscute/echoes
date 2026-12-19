package com.wdiscute.echoes.item.buildingstick;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class BuildingStickScreen extends AbstractContainerScreen<BuildingStickMenu>
{
    public BuildingStickScreen(BuildingStickMenu menu, Inventory inv, Component title)
    {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 224;
        inventoryLabelY = 131;
    }

    @Override
    protected void init()
    {
        super.init();
        //size
        addRenderableWidget(Button.builder(Component.literal("-"), o -> click(BuildingStickMenu.SIZE_DOWN))
                .bounds(leftPos + 88, topPos + 18, 16, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+"), o -> click(BuildingStickMenu.SIZE_UP))
                .bounds(leftPos + 152, topPos + 18, 16, 16).build());
    }

    private void click(int id)
    {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick)
    {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY)
    {
        int x = leftPos;
        int y = topPos;

        //slots
        for (Slot slot : menu.slots)
        {
            if (slot.isActive())
            {
                guiGraphics.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF373737);
                guiGraphics.fill(x + slot.x, y + slot.y, x + slot.x + 17, y + slot.y + 17, 0xFFFFFFFF);
                guiGraphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF8B8B8B);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY)
    {
        BuildingStickSettings settings = menu.getSettings();

        //title and inventory
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, 0xFFFFFFFF, true);
        guiGraphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFFFFFFF, true);

        //size
        Component size = Component.translatable("gui.echoes.building_stick.size", settings.size());
        guiGraphics.drawString(font, size, 128 - font.width(size) / 2, 22, 0xFFFFFFFF, true);

        //swap arrows
        if (settings.mode() == BuildingStickSettings.Mode.SWAP)
        {
            for (int i = 0; i < BuildingStickSettings.ROWS; i++)
                guiGraphics.drawString(font, "→", 38 + i / 5 * 84, 42 + i % 5 * 18, 0xFFFFFFFF, true);
        }

        //placed block
        else
        {
            Component block = Component.translatable("gui.echoes.building_stick.block");
            guiGraphics.drawString(font, block, 128 - font.width(block) / 2, 42, 0xFFFFFFFF, true);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)
    {
        //size
        if (scrollY > 0)
            click(BuildingStickMenu.SIZE_UP);
        else if (scrollY < 0)
            click(BuildingStickMenu.SIZE_DOWN);

        return true;
    }
}
