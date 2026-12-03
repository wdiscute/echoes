package com.wdiscute.echoes.blocks.marker;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class TimelessMarkerScreen extends Screen implements MenuAccess<TimelessMarkerMenu>
{
    TimelessMarkerMenu menu;

    List<Button> typeButtons = new ArrayList<>();

    public TimelessMarkerScreen(TimelessMarkerMenu menu, Inventory inv, Component title)
    {
        super(title);
        this.menu = menu;
    }

    @Override
    public TimelessMarkerMenu getMenu()
    {
        return menu;
    }

    @Override
    protected void init()
    {
        typeButtons.clear();

        TimelessMarkerBlock.Type[] types = TimelessMarkerBlock.Type.values();
        int rows = (types.length + 1) / 2;
        int y = height / 2 - rows * 11;

        //two columns of type buttons
        for (int i = 0; i < types.length; i++)
        {
            int id = i;
            int x = i % 2 == 0 ? width / 2 - 125 : width / 2 + 5;
            int buttonY = y + (i / 2) * 22;

            Button button = addRenderableWidget(Button.builder(Component.literal(types[i].getSerializedName()), o ->
            {
                click(id);
                onClose();
            })
                    .bounds(x, buttonY, 120, 20).build());
            typeButtons.add(button);
        }
    }

    private void click(int id)
    {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick)
    {
        BlockState state = minecraft.level.getBlockState(menu.pos);
        if (!state.hasProperty(TimelessMarkerBlock.TYPE))
        {
            onClose();
            return;
        }

        //current type is greyed out
        int current = state.getValue(TimelessMarkerBlock.TYPE).ordinal();
        for (int i = 0; i < typeButtons.size(); i++)
            typeButtons.get(i).active = i != current;

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        int rows = (typeButtons.size() + 1) / 2;
        guiGraphics.drawCenteredString(font, title, width / 2, height / 2 - rows * 11 - 16, 0xFFFFFF);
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
