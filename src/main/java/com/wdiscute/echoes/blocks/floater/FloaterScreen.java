package com.wdiscute.echoes.blocks.floater;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class FloaterScreen extends Screen implements MenuAccess<FloaterMenu>
{
    FloaterMenu menu;

    Button forwardButton;
    Button leftButton;
    Button rightButton;
    Button backButton;
    Button upButton;
    Button downButton;

    public FloaterScreen(FloaterMenu menu, Inventory inv, Component title)
    {
        super(title);
        this.menu = menu;
    }

    @Override
    public FloaterMenu getMenu()
    {
        return menu;
    }

    @Override
    protected void init()
    {
        int x = width / 2;
        int y = height / 2 - 50;

        //arrows
        forwardButton = addButton(x - 10, y, FloaterMenu.FORWARD);
        leftButton = addButton(x - 32, y + 22, FloaterMenu.LEFT);
        rightButton = addButton(x + 12, y + 22, FloaterMenu.RIGHT);
        backButton = addButton(x - 10, y + 44, FloaterMenu.BACK);

        //up/down
        upButton = addButton(x + 42, y, FloaterMenu.UP);
        downButton = addButton(x + 42, y + 44, FloaterMenu.DOWN);

        //consume
        addRenderableWidget(Button.builder(Component.literal("Consume blocks"), o ->
        {
            click(FloaterMenu.CONSUME);
            onClose();
        }).bounds(width / 2 - 125, y + 100, 120, 20).build());

        //release
        addRenderableWidget(Button.builder(Component.literal("Place blocks back"), o ->
        {
            click(FloaterMenu.RELEASE);
            onClose();
        }).bounds(width / 2 + 5, y + 100, 120, 20).build());
    }

    private Button addButton(int x, int y, int id)
    {
        //shift click shrinks that side instead
        return addRenderableWidget(Button.builder(Component.empty(), o -> click(hasShiftDown() ? id + FloaterMenu.SHRINK : id)).bounds(x, y, 20, 20).build());
    }

    private void click(int id)
    {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick)
    {
        //arrows point the other way while shift is held
        boolean shift = hasShiftDown();
        forwardButton.setMessage(Component.literal(shift ? "▼" : "▲"));
        leftButton.setMessage(Component.literal(shift ? "▶" : "◀"));
        rightButton.setMessage(Component.literal(shift ? "◀" : "▶"));
        backButton.setMessage(Component.literal(shift ? "▲" : "▼"));
        upButton.setMessage(Component.literal(shift ? "Dn" : "Up"));
        downButton.setMessage(Component.literal(shift ? "Up" : "Dn"));

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        if (!(minecraft.level.getBlockEntity(menu.pos) instanceof FloaterBlockEntity fbe))
        {
            onClose();
            return;
        }

        int x = width / 2;
        int y = height / 2 - 50;

        //size relative to where the player is looking
        int sizeX = fbe.maxX - fbe.minX + 1;
        int sizeY = fbe.maxY - fbe.minY + 1;
        int sizeZ = fbe.maxZ - fbe.minZ + 1;
        boolean facingX = minecraft.player.getDirection().getAxis() == Direction.Axis.X;
        int areaWidth = facingX ? sizeZ : sizeX;
        int areaDepth = facingX ? sizeX : sizeZ;

        //size
        guiGraphics.drawCenteredString(font, areaWidth + " x " + sizeY + " x " + areaDepth, x, y - 16, 0xFFFFFF);
        guiGraphics.drawCenteredString(font, "shift click to shrink", x, y + 72, 0xAAAAAA);

        //stored blocks
        guiGraphics.drawCenteredString(font, "Stored: " + fbe.blocks.size(), width / 2, y + 126, 0xAAAAAA);
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!minecraft.player.isAlive() || minecraft.player.isRemoved())
            onClose();
    }

    @Override
    public void onClose()
    {
        minecraft.player.closeContainer();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }
}
