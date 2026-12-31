package com.wdiscute.echoes.builder.client;

import com.wdiscute.echoes.builder.BuilderLevel;
import com.wdiscute.echoes.network.ECCBMyLevelsPayload;
import com.wdiscute.echoes.network.ECSBBuilderActionPayload;
import com.wdiscute.echoes.network.ECSBBuilderActionPayload.Action;
import com.wdiscute.echoes.timeless.TimelessLevelEntry;
import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MyLevelsScreen extends BuilderScreen
{
    record Row(int y, @Nullable TimelessLevelEntry template, @Nullable ECCBMyLevelsPayload.Entry level)
    {
        //rows are either a built-in level or one of the player's
        Component name()
        {
            if (level == null) return BuilderClient.getTemplateName(template.id());
            return Component.literal(level.name());
        }

        Component info()
        {
            if (level == null) return BuilderLevel.getBuildableType(template.type()).getName();
            if (level.deleted()) return Component.translatable("echoes.level_builder.deleted");
            if (level.beaten()) return Component.translatable("echoes.level_builder.info_beaten", level.type().getName());
            return level.type().getName();
        }

        boolean deleted()
        {
            return level != null && level.deleted();
        }

        boolean canRename()
        {
            return level != null && !level.deleted();
        }

        //from right to left
        List<Action> actions()
        {
            if (level == null) return List.of(Action.PLAYTEST_TEMPLATE, Action.IMPORT_TEMPLATE);
            if (level.deleted()) return List.of(Action.RESTORE);
            return List.of(Action.DELETE, Action.SETTINGS, Action.COPY, Action.ENTER);
        }
    }

    final ECCBMyLevelsPayload payload;
    final List<ECCBMyLevelsPayload.Entry> levels;
    final List<Row> rows = new ArrayList<>();
    //where the new and import level buttons and the built-in levels are in the list
    int newLevelY;
    int builtInY;
    //level being renamed
    @Nullable UUID renaming = null;
    BuilderTextBox nameBox;
    //level being held and where it was in the list
    @Nullable UUID holding = null;
    int heldFrom;
    //where the mouse grabbed the row and where it is now
    double grabY;
    double pressY;
    double dragY;
    //the mouse moved since the level was grabbed
    boolean dragging = false;

    public MyLevelsScreen(ECCBMyLevelsPayload payload)
    {
        super(Component.translatable("echoes.level_builder.level_selector"), 420, 320);
        this.subtitle = null;
        this.hasFooter = false;
        this.payload = payload;
        this.levels = new ArrayList<>(payload.levels());
    }

    @Override
    protected void init()
    {
        super.init();
        finishRename();
        makeRows();

        //back to the main menu
        if (minecraft.level == null)
            addTopButton(Component.translatable("echoes.level_builder.main_screen"), this::onClose);
    }

    private void makeRows()
    {
        //levels made by players
        rows.clear();
        int y = 24;
        for (ECCBMyLevelsPayload.Entry level : levels)
        {
            rows.add(new Row(y, null, level));
            y += 32;
        }

        //room for the no levels text
        if (levels.isEmpty())
            y += 22;

        //new and import level buttons
        newLevelY = y;
        y += 26;

        //built-in levels
        builtInY = y;
        y += 18;
        for (TimelessLevelEntry template : payload.templates())
        {
            rows.add(new Row(y, template, null));
            y += 32;
        }
    }

    private static Component getActionName(Action action)
    {
        return switch (action)
        {
            case IMPORT_TEMPLATE -> Component.translatable("echoes.level_builder.import_level");
            case PLAYTEST_TEMPLATE -> Component.translatable("echoes.level_builder.playtest");
            case ENTER -> Component.translatable("echoes.level_builder.open");
            case COPY -> Component.translatable("echoes.level_builder.copy");
            case SETTINGS -> Component.translatable("echoes.level_builder.settings");
            case RESTORE -> Component.translatable("echoes.level_builder.restore");
            default -> Component.translatable("echoes.level_builder.delete");
        };
    }

    //icon shown instead of the name, null if none
    private static @Nullable String getActionIcon(Action action)
    {
        return switch (action)
        {
            case COPY -> "copy";
            case SETTINGS -> "settings";
            case DELETE -> "delete";
            default -> null;
        };
    }

    private int getActionWidth(Action action)
    {
        return getActionIcon(action) == null ? font.width(getActionName(action)) + 12 : 18;
    }

    //left side of the buttons
    private int getButtonsX(Row row)
    {
        int x = panelX + panelW - 12;
        for (Action action : row.actions())
            x -= getActionWidth(action) + 4;
        return x;
    }

    private boolean overNewLevel(int y, double mouseX, double mouseY)
    {
        return ConfigScreen.inside(mouseX, mouseY, width / 2 - 93, y + newLevelY, 90, 18);
    }

    private boolean overImportLevel(int y, double mouseX, double mouseY)
    {
        return ConfigScreen.inside(mouseX, mouseY, width / 2 + 3, y + newLevelY, 90, 18);
    }

    private boolean overName(Row row, int y, double mouseX, double mouseY)
    {
        return ConfigScreen.inside(mouseX, mouseY, panelX + 14, y + row.y + 2, Math.min(font.width(row.name()) + 8, getButtonsX(row) - panelX - 20), 13);
    }

    private void send(Action action, Row row)
    {
        if (action == Action.IMPORT_TEMPLATE)
        {
            BuilderClient.importTemplate(row.template);
            return;
        }

        if (action == Action.PLAYTEST_TEMPLATE)
        {
            BuilderClient.send(new ECSBBuilderActionPayload(action, Util.NIL_UUID, "", row.template.id().toString(), 0));
            return;
        }

        //main menu
        if (minecraft.level == null)
        {
            if (action == Action.DELETE || action == Action.RESTORE)
            {
                BuilderClient.editLevel(row.level.uuid(), action, "");
                BuilderClient.open();
            }
            else
                BuilderClient.join(new ECSBBuilderActionPayload(action, row.level.uuid()));
            return;
        }

        PacketDistributor.sendToServer(new ECSBBuilderActionPayload(action, row.level.uuid()));
        if (action == Action.ENTER)
            onClose();
    }

    private void startRename(Row row)
    {
        renaming = row.level.uuid();
        nameBox = addWidget(new BuilderTextBox(font, panelX + 13, 0, getButtonsX(row) - panelX - 15, Component.translatable("echoes.level_builder.name")));
        nameBox.setValue(row.level.name());
        setFocused(nameBox);
    }

    private void stopRename()
    {
        renaming = null;
        removeWidget(nameBox);
        setFocused(null);
    }

    //saves the typed name
    private void finishRename()
    {
        if (renaming == null) return;

        UUID uuid = renaming;
        String name = nameBox.getValue().strip();
        stopRename();
        if (name.isEmpty()) return;

        for (int i = 0; i < levels.size(); i++)
        {
            ECCBMyLevelsPayload.Entry level = levels.get(i);
            if (level.uuid().equals(uuid) && !level.name().equals(name))
            {
                levels.set(i, new ECCBMyLevelsPayload.Entry(uuid, name, level.type(), level.beaten(), level.deleted()));
                if (minecraft.level == null)
                    BuilderClient.editLevel(uuid, Action.RENAME, name);
                else
                    PacketDistributor.sendToServer(new ECSBBuilderActionPayload(Action.RENAME, uuid, name, "", 0));
            }
        }

        makeRows();
    }

    private int getHeldIndex()
    {
        for (int i = 0; i < levels.size(); i++)
            if (levels.get(i).uuid().equals(holding)) return i;

        return heldFrom;
    }

    //top of the row being dragged, stays inside my levels
    private int getDraggedY(int y)
    {
        return Mth.clamp((int) (dragY - grabY), y + 24, y + 24 + (levels.size() - 1) * 32);
    }

    //moves the dragged level to the closest place in the list
    private void updateDrag(int y)
    {
        int from = getHeldIndex();
        int to = (getDraggedY(y) - y - 24 + 16) / 32;
        if (from == to) return;

        levels.add(to, levels.remove(from));
        makeRows();
    }

    //saves the new place
    private void finishDrag()
    {
        int index = getHeldIndex();
        if (index == heldFrom) return;

        //level that was in this place before
        UUID target = levels.get(index > heldFrom ? index - 1 : index + 1).uuid();
        if (minecraft.level == null)
            BuilderClient.moveLevel(holding, target);
        else
            PacketDistributor.sendToServer(new ECSBBuilderActionPayload(Action.MOVE, holding, "", target.toString(), 0));
    }

    @Override
    protected int getListHeight()
    {
        return builtInY + 20 + payload.templates().size() * 32;
    }

    @Override
    protected void renderList(GuiGraphics guiGraphics, int y, int mouseX, int mouseY)
    {
        //nothing is hovered while dragging
        if (dragging)
        {
            updateDrag(y);
            mouseX = -1000;
        }

        //no levels made yet
        if (levels.isEmpty())
            ScreenUtils.centeredText(guiGraphics, font, Component.translatable("echoes.level_builder.no_levels"), width / 2, y + 30, ConfigScreen.TEXT_DIM, false);

        //section headers
        renderHeader(guiGraphics, "my_levels", y + 6, panelX + panelW - 12);
        renderHeader(guiGraphics, "built_in", y + builtInY, panelX + panelW - 12);

        //new and import level
        BuilderFlatButton.draw(guiGraphics, Component.translatable("echoes.level_builder.new"), width / 2 - 93, y + newLevelY, 90, true, overNewLevel(y, mouseX, mouseY), true);
        BuilderFlatButton.draw(guiGraphics, Component.translatable("echoes.level_builder.import"), width / 2 + 3, y + newLevelY, 90, false, overImportLevel(y, mouseX, mouseY), true);

        for (Row row : rows)
            if (!isDragged(row))
                renderRow(guiGraphics, row, y, y + row.y, mouseX, mouseY);

        //dragged level on top of the others
        for (Row row : rows)
        {
            if (isDragged(row))
            {
                ConfigScreen.rect(guiGraphics, panelX + 10, getDraggedY(y), panelW - 22, 28, 0xFF0A0B0E);
                renderRow(guiGraphics, row, y, getDraggedY(y), mouseX, mouseY);
            }
        }
    }

    private boolean isDragged(Row row)
    {
        return dragging && row.level != null && row.level.uuid().equals(holding);
    }

    private void renderRow(GuiGraphics guiGraphics, Row row, int y, int rowY, int mouseX, int mouseY)
    {
        //band, green marker once beaten
        boolean hovered = isDragged(row) || ConfigScreen.inside(mouseX, mouseY, panelX + 10, rowY, panelW - 22, 28);
        boolean beaten = row.canRename() && row.level.beaten();
        ConfigScreen.rect(guiGraphics, panelX + 10, rowY, panelW - 22, 28, hovered ? 0x16FFFFFF : 0x0CFFFFFF);
        ScreenUtils.fill(guiGraphics, panelX + 10, rowY + 4, 2, 20, beaten ? BuilderLevelScreen.READY : ConfigScreen.TEXT_DIM);

        //buttons
        int x = panelX + panelW - 16;
        for (Action action : row.actions())
        {
            String icon = getActionIcon(action);
            int w = getActionWidth(action);
            x -= w;
            boolean overButton = ConfigScreen.inside(mouseX, mouseY, x, rowY + 5, w, 18);
            int iconColor = overButton ? ConfigScreen.TEXT : ConfigScreen.TEXT_DIM;
            if (action == Action.DELETE)
                iconColor = ConfigScreen.ERROR;

            if (icon != null)
                BuilderFlatButton.drawIcon(guiGraphics, icon, x, rowY + 5, overButton, iconColor);
            else
                BuilderFlatButton.draw(guiGraphics, getActionName(action), x, rowY + 5, w, action == Action.ENTER || action == Action.IMPORT_TEMPLATE, overButton, true);
            x -= 4;

            //tooltips
            if (overButton && icon != null)
                setTooltipForNextRenderPass(getActionName(action));
            if (overButton && action == Action.IMPORT_TEMPLATE)
                setTooltipForNextRenderPass(Component.translatable("echoes.level_builder.import_level.info"));
            if (overButton && action == Action.PLAYTEST_TEMPLATE)
                setTooltipForNextRenderPass(Component.translatable("echoes.level_builder.playtest.info"));
        }

        if (row.level != null && row.level.uuid().equals(renaming))
        {
            //name being typed
            nameBox.setY(rowY + 10);
            nameBox.render(guiGraphics, mouseX, mouseY, 0);
        }
        else
        {
            //name, underlined when it can be clicked
            Component name = row.name();
            if (row.canRename() && overName(row, y, mouseX, mouseY))
            {
                name = name.copy().withStyle(ChatFormatting.UNDERLINE);
                setTooltipForNextRenderPass(Component.translatable("echoes.level_builder.rename"));
            }
            ScreenUtils.scrollingText(guiGraphics, font, name, panelX + 18, x - 2, rowY + 5, row.deleted() ? ConfigScreen.TEXT_DIM : ConfigScreen.TEXT, false);

            //type
            ScreenUtils.scrollingText(guiGraphics, font, row.info(), panelX + 18, x - 2, rowY + 16, ConfigScreen.TEXT_DIM, false);
        }
    }

    @Override
    protected boolean clickList(int y, double mouseX, double mouseY)
    {
        //new level
        if (overNewLevel(y, mouseX, mouseY))
        {
            minecraft.setScreen(new BuilderNewLevelScreen(this, payload.templates().stream().map(TimelessLevelEntry::id).toList()));
            return true;
        }

        //import level
        if (overImportLevel(y, mouseX, mouseY))
        {
            minecraft.setScreen(new BuilderImportScreen(this));
            return true;
        }

        for (Row row : rows)
        {
            //buttons
            int x = panelX + panelW - 16;
            for (Action action : row.actions())
            {
                int w = getActionWidth(action);
                x -= w;

                if (ConfigScreen.inside(mouseX, mouseY, x, y + row.y + 5, w, 18))
                {
                    send(action, row);
                    return true;
                }
                x -= 4;
            }

            //grab
            if (row.level != null && !row.level.uuid().equals(renaming) && ConfigScreen.inside(mouseX, mouseY, panelX + 10, y + row.y, panelW - 22, 28))
            {
                holding = row.level.uuid();
                heldFrom = getHeldIndex();
                grabY = mouseY - y - row.y;
                pressY = mouseY;
                dragY = mouseY;
                dragging = false;
            }
        }

        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button)
    {
        //clicking anywhere else saves the name
        if (renaming != null && !nameBox.clicked(mouseX, mouseY))
            finishRename();

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY)
    {
        if (holding != null)
        {
            this.dragY = mouseY;
            if (Math.abs(mouseY - pressY) > 3)
                dragging = true;
            return true;
        }

        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button)
    {
        if (button == 0 && holding != null)
        {
            if (dragging)
                finishDrag();
            else
                clickName(mouseX, mouseY);

            holding = null;
            dragging = false;
        }

        return super.mouseReleased(mouseX, mouseY, button);
    }

    //renames the held level if its name was clicked
    private void clickName(double mouseX, double mouseY)
    {
        for (Row row : rows)
        {
            if (row.canRename() && row.level.uuid().equals(holding) && overName(row, listY - (int) scroll, mouseX, mouseY))
            {
                startRename(row);
                ConfigScreen.playClick();
            }
        }
    }

    @Override
    public void tick()
    {
        if (!dragging) return;

        //scroll when dragging near the edges of the list
        if (dragY < listY + 16)
            scrollTarget -= 12;
        if (dragY > listY + listH - 16 && newLevelY - scrollTarget > listH)
            scrollTarget += 12;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers)
    {
        if (renaming != null && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER))
        {
            finishRename();
            return true;
        }

        //escape keeps the old name
        if (renaming != null && keyCode == GLFW.GLFW_KEY_ESCAPE)
        {
            stopRename();
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed()
    {
        finishRename();
    }
}
