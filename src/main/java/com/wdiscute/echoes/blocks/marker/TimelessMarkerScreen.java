package com.wdiscute.echoes.blocks.marker;

import com.wdiscute.echoes.builder.client.BuilderFlatButton;
import com.wdiscute.echoes.builder.client.BuilderScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class TimelessMarkerScreen extends BuilderScreen implements MenuAccess<TimelessMarkerMenu>
{
    TimelessMarkerMenu menu;

    List<BuilderFlatButton> typeButtons = new ArrayList<>();

    public TimelessMarkerScreen(TimelessMarkerMenu menu, Inventory inv, Component title)
    {
        super(title, 280, 44 + (TimelessMarkerBlock.Type.values().length + 1) / 2 * 22);
        this.menu = menu;
        subtitle = null;
        hasFooter = false;
    }

    @Override
    public TimelessMarkerMenu getMenu()
    {
        return menu;
    }

    @Override
    protected void init()
    {
        super.init();
        typeButtons.clear();

        TimelessMarkerBlock.Type[] types = TimelessMarkerBlock.Type.values();

        //two columns of type buttons
        for (int i = 0; i < types.length; i++)
        {
            int id = i;
            int x = panelX + 12 + i % 2 * 130;
            int y = listY + 8 + i / 2 * 22;

            typeButtons.add(addRenderableWidget(new BuilderFlatButton(types[i].getName(), false, x, y, 126, () ->
            {
                click(id);
                onClose();
            })));
        }
    }

    private void click(int id)
    {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void renderPanel(GuiGraphics guiGraphics, int mouseX, int mouseY)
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
