package com.wdiscute.echoes.item.buildingstick;

import com.wdiscute.echoes.builder.client.BuilderFlatButton;
import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class BuildingStickScreen extends AbstractContainerScreen<BuildingStickMenu>
{
    BuilderFlatButton faceButton;

    public BuildingStickScreen(BuildingStickMenu menu, Inventory inv, Component title)
    {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 224;
    }

    @Override
    protected void init()
    {
        super.init();
        //size, not used by floating pillar
        if (menu.getSettings().mode() != BuildingStickSettings.Mode.FLOATING_PILLAR)
        {
            addRenderableWidget(new BuilderFlatButton(Component.literal("-"), false, leftPos + 92, topPos + 7, 14, () -> click(BuildingStickMenu.SIZE_DOWN)));
            addRenderableWidget(new BuilderFlatButton(Component.literal("+"), false, leftPos + 154, topPos + 7, 14, () -> click(BuildingStickMenu.SIZE_UP)));
        }

        //face, not used by swap and floating pillar
        faceButton = new BuilderFlatButton(Component.empty(), false, leftPos + 38, topPos + 100, 100, () -> click(BuildingStickMenu.NEXT_FACE));
        if (menu.getSettings().mode().usesBlock())
            addRenderableWidget(faceButton);
    }

    private void click(int id)
    {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick)
    {
        faceButton.setMessage(Component.translatable("gui.echoes.building_stick.face", menu.getSettings().face().getName()));
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY)
    {
        BuildingStickSettings settings = menu.getSettings();
        int x = leftPos;
        int y = topPos;

        //panel
        ConfigScreen.rect(guiGraphics, x - 1, y - 1, imageWidth + 2, imageHeight + 2, 0x60000000);
        ConfigScreen.rect(guiGraphics, x, y, imageWidth, imageHeight, ConfigScreen.PANEL);

        //name and mode
        ScreenUtils.text(guiGraphics, font, title, x + 8, y + 8, ConfigScreen.TEXT, false, 80);
        ScreenUtils.text(guiGraphics, font, settings.mode().getName(), x + 8, y + 18, ConfigScreen.TEXT_DIM, false);
        ScreenUtils.fill(guiGraphics, x, y + 31, imageWidth, 1, ConfigScreen.LINE);

        //size
        if (settings.mode() != BuildingStickSettings.Mode.FLOATING_PILLAR)
            ScreenUtils.centeredText(guiGraphics, font, Component.translatable("gui.echoes.building_stick.size", settings.size()), x + 130, y + 12, ConfigScreen.TEXT, false);

        //swap arrows
        if (settings.mode() == BuildingStickSettings.Mode.SWAP)
        {
            for (int i = 0; i < BuildingStickSettings.ROWS; i++)
                ScreenUtils.text(guiGraphics, font, Component.literal("→"), x + 42 + i / 5 * 84, y + 42 + i % 5 * 18, ConfigScreen.TEXT_DIM, false);
        }

        //placed block
        else if (settings.mode().usesBlock())
            ScreenUtils.centeredText(guiGraphics, font, Component.translatable("gui.echoes.building_stick.block"), x + 88, y + 62, ConfigScreen.TEXT_DIM, false);

        //inventory
        Component inventory = playerInventoryTitle.copy().withStyle(ChatFormatting.BOLD);
        int lineX = x + 14 + font.width(inventory);
        ScreenUtils.text(guiGraphics, font, inventory, x + 8, y + 131, ConfigScreen.TEXT_DIM, false);
        ScreenUtils.fill(guiGraphics, lineX, y + 135, x + 169 - lineX, 1, ConfigScreen.LINE);

        //slots
        for (Slot slot : menu.slots)
            if (slot.isActive())
                ScreenUtils.fill(guiGraphics, x + slot.x, y + slot.y, 17, 17, slot == hoveredSlot ? ConfigScreen.FIELD_HOVER : ConfigScreen.FIELD);
    }

    //drawn with the slots
    @Override
    protected void renderSlotHighlight(GuiGraphics guiGraphics, Slot slot, int mouseX, int mouseY, float partialTick)
    {
    }

    //drawn with the panel
    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY)
    {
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
