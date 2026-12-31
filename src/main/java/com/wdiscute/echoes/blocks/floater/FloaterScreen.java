package com.wdiscute.echoes.blocks.floater;

import com.wdiscute.echoes.builder.client.BuilderFlatButton;
import com.wdiscute.echoes.builder.client.BuilderScreen;
import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class FloaterScreen extends BuilderScreen implements MenuAccess<FloaterMenu>
{
    FloaterMenu menu;

    BuilderFlatButton forwardButton;
    BuilderFlatButton leftButton;
    BuilderFlatButton rightButton;
    BuilderFlatButton backButton;
    BuilderFlatButton upButton;
    BuilderFlatButton downButton;

    public FloaterScreen(FloaterMenu menu, Inventory inv, Component title)
    {
        super(title, 310, 154);
        this.menu = menu;
        subtitle = Component.translatable("gui.echoes.floater.shrink");
        darkBackground = false;
    }

    @Override
    public FloaterMenu getMenu()
    {
        return menu;
    }

    @Override
    protected void init()
    {
        super.init();

        int x = width / 2 - 50;
        int y = listY + 22;

        //arrows
        forwardButton = addButton(x + 22, y, 18, FloaterMenu.FORWARD);
        leftButton = addButton(x, y + 22, 18, FloaterMenu.LEFT);
        rightButton = addButton(x + 44, y + 22, 18, FloaterMenu.RIGHT);
        backButton = addButton(x + 22, y + 44, 18, FloaterMenu.BACK);

        //up/down
        upButton = addButton(x + 76, y, 24, FloaterMenu.UP);
        downButton = addButton(x + 76, y + 44, 24, FloaterMenu.DOWN);

        //consume
        addFooterButton(Component.translatable("gui.echoes.floater.consume"), true, () ->
        {
            click(FloaterMenu.CONSUME);
            onClose();
        });

        //release
        addFooterButton(Component.translatable("gui.echoes.floater.release"), false, () ->
        {
            click(FloaterMenu.RELEASE);
            onClose();
        });
    }

    private BuilderFlatButton addButton(int x, int y, int w, int id)
    {
        //shift click shrinks that side instead
        return addRenderableWidget(new BuilderFlatButton(Component.empty(), false, x, y, w, () -> click(hasShiftDown() ? id + FloaterMenu.SHRINK : id)));
    }

    private void click(int id)
    {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void renderPanel(GuiGraphics guiGraphics, int mouseX, int mouseY)
    {
        //arrows point the other way while shift is held
        boolean shift = hasShiftDown();
        forwardButton.setMessage(Component.literal(shift ? "▼" : "▲"));
        leftButton.setMessage(Component.literal(shift ? "▶" : "◀"));
        rightButton.setMessage(Component.literal(shift ? "◀" : "▶"));
        backButton.setMessage(Component.literal(shift ? "▲" : "▼"));
        upButton.setMessage(Component.literal(shift ? "Dn" : "Up"));
        downButton.setMessage(Component.literal(shift ? "Up" : "Dn"));

        if (!(minecraft.level.getBlockEntity(menu.pos) instanceof FloaterBlockEntity fbe))
        {
            onClose();
            return;
        }

        //size relative to where the player is looking
        int sizeX = fbe.maxX - fbe.minX + 1;
        int sizeY = fbe.maxY - fbe.minY + 1;
        int sizeZ = fbe.maxZ - fbe.minZ + 1;
        boolean facingX = minecraft.player.getDirection().getAxis() == Direction.Axis.X;
        int areaWidth = facingX ? sizeZ : sizeX;
        int areaDepth = facingX ? sizeX : sizeZ;

        //size
        ScreenUtils.centeredText(guiGraphics, font, Component.literal(areaWidth + " x " + sizeY + " x " + areaDepth), width / 2, listY + 8, ConfigScreen.TEXT, false);

        //stored blocks
        ScreenUtils.text(guiGraphics, font, Component.translatable("gui.echoes.floater.stored", fbe.blocks.size()), panelX + 12, panelY + panelH - 19, ConfigScreen.TEXT_DIM, false);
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
}
