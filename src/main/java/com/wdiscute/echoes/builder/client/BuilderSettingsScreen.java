package com.wdiscute.echoes.builder.client;

import com.wdiscute.echoes.builder.BuilderField;
import com.wdiscute.echoes.network.ECCBBuilderLevelPayload;
import com.wdiscute.echoes.network.ECSBBuilderActionPayload;
import com.wdiscute.echoes.network.ECSBBuilderActionPayload.Action;
import com.wdiscute.echoes.restrictions.Restriction;
import com.wdiscute.echoes.timeless.type.TimelessType;
import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class BuilderSettingsScreen extends BuilderScreen
{
    record Row(Restriction restriction, List<BuilderFieldBox> boxes)
    {
        int height()
        {
            return boxes.isEmpty() ? 26 : 38;
        }
    }

    //room for the names of the restrictions
    private static final int NAME_W = 80;

    public ECCBBuilderLevelPayload payload;
    //opened from the level selector
    final boolean fromSelector;
    final List<Row> rows = new ArrayList<>();
    BuilderFieldBox author;
    BuilderFieldBox weight;
    //fields of the objective
    final List<BuilderFieldBox> objectiveBoxes = new ArrayList<>();
    int restrictionsY;

    public BuilderSettingsScreen(ECCBBuilderLevelPayload payload)
    {
        super(Component.translatable("echoes.level_builder.level_settings"), 420, 320);
        this.subtitle = title;
        this.hasFooter = false;
        this.payload = payload;
        this.fromSelector = payload.onlySettings();
    }

    //name of the level
    @Override
    public Component getTitle()
    {
        return Component.literal(payload.level().name());
    }

    @Override
    protected void init()
    {
        super.init();
        addTopButton(CommonComponents.GUI_BACK, this::onClose);
        int x = panelX + 10;
        int half = (panelW - 26) / 2;

        //author and weight
        author = addRenderableWidget(new BuilderFieldBox(font, x, panelY + 49, half, BuilderField.text("echoes.level_builder.author_label", payload.settings().author(), 40, o -> o.isBlank() ? null : o)));
        weight = addRenderableWidget(new BuilderFieldBox(font, x + half + 6, panelY + 49, half, BuilderField.number("echoes.level_builder.weight_label", payload.settings().weight(), 0, 10000, o -> o)));
        weight.setTooltip(tooltip("weight"));

        //objective
        List<TimelessType> types = TimelessType.getBuildableTypes();
        List<ResourceLocation> ids = types.stream().map(TimelessType::getId).toList();
        TimelessType type = payload.level().type();
        BuilderDropdown objective = addRenderableWidget(new BuilderDropdown(x, panelY + 83, half, Component.translatable("echoes.level_builder.type"),
                types.stream().map(TimelessType::getName).toList(), ids.indexOf(type.getId()), o -> send(Action.SET_TYPE, "", ids.get(o).toString(), 0)));
        objective.tooltips = types.stream().map(TimelessType::getInfo).toList();

        //fields of the objective, 2 per row
        objectiveBoxes.clear();
        List<BuilderField<TimelessType>> objectiveFields = type.getBuilderFields();
        int smallW = (half - 6) / 2;
        for (int i = 0; i < objectiveFields.size(); i++)
        {
            //the last one takes the whole row when it's alone
            boolean alone = i % 2 == 0 && i == objectiveFields.size() - 1;
            int boxX = i % 2 == 0 ? x + half + 6 : x + half * 2 + 6 - smallW;
            objectiveBoxes.add(addRenderableWidget(new BuilderFieldBox(font, boxX, panelY + 83 + i / 2 * 34, alone ? half : smallW, objectiveFields.get(i))));
        }

        //below the objective, even without fields
        restrictionsY = panelY + 74 + Math.max(1, (objectiveFields.size() + 1) / 2) * 34;

        //add a restriction
        List<Restriction> restrictions = Restriction.getBuildableRestrictions();
        List<Component> names = new ArrayList<>(List.of(Component.translatable("echoes.level_builder.add_restriction")));
        names.addAll(restrictions.stream().map(Restriction::getName).toList());
        List<Component> tooltips = new ArrayList<>(List.of(Component.translatable("echoes.level_builder.add_restriction.info")));
        tooltips.addAll(restrictions.stream().map(Restriction::getInfo).toList());
        BuilderDropdown add = addRenderableWidget(new BuilderDropdown(x + half + 6, restrictionsY, half, names.getFirst(), names, 0,
                o -> send(Action.ADD_RESTRICTION, "", restrictions.get(o - 1).getId().toString(), 0)));
        add.tooltips = tooltips;

        //restrictions
        rows.clear();
        for (Restriction restriction : payload.settings().restrictions())
        {
            List<BuilderFieldBox> boxes = new ArrayList<>();
            List<? extends BuilderField<?>> fields = restriction.getBuilderFields();
            for (int i = 0; i < fields.size(); i++)
            {
                int w = (getTrashX() - panelX - 24 - NAME_W - (fields.size() - 1) * 6) / fields.size();
                boxes.add(addWidget(new BuilderFieldBox(font, panelX + 18 + NAME_W + i * (w + 6), 0, w, fields.get(i))));
            }
            rows.add(new Row(restriction, boxes));
        }

        listY = restrictionsY + 24;
        listH = getListEnd() - listY;
    }

    //level sent again by the server
    public void setPayload(ECCBBuilderLevelPayload payload)
    {
        this.payload = payload;
        rebuildWidgets();
    }

    //get the level again with what was just typed
    @Override
    public void resize(Minecraft minecraft, int width, int height)
    {
        send(fromSelector ? Action.SETTINGS : Action.OPEN, "", "", 0);
        super.resize(minecraft, width, height);
    }

    private void send(Action action, String name, String text, long value)
    {
        saveFields();
        PacketDistributor.sendToServer(new ECSBBuilderActionPayload(action, payload.level().uuid(), name, text, value));
    }

    private void saveField(BuilderFieldBox box, Action action, long value)
    {
        if (!box.isChanged()) return;

        box.saved = box.getValue();
        PacketDistributor.sendToServer(new ECSBBuilderActionPayload(action, payload.level().uuid(), box.field.translationKey(), box.saved, value));
    }

    private void saveFields()
    {
        saveField(author, Action.SET_AUTHOR, 0);
        saveField(weight, Action.SET_WEIGHT, 0);
        for (BuilderFieldBox box : objectiveBoxes)
            saveField(box, Action.SET_FIELD, 0);

        for (int i = 0; i < rows.size(); i++)
            for (BuilderFieldBox box : rows.get(i).boxes)
                saveField(box, Action.SET_RESTRICTION_FIELD, i);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button)
    {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;

        //clicking on nothing stops typing
        setFocused(null);
        return false;
    }

    @Override
    protected void renderPanel(GuiGraphics guiGraphics, int mouseX, int mouseY)
    {
        ScreenUtils.text(guiGraphics, font, Component.translatable("echoes.level_builder.objective_label"), panelX + 12, panelY + 72, ConfigScreen.TEXT_DIM, false);
        renderHeader(guiGraphics, "restrictions", restrictionsY + 1, width / 2 - 3);
    }

    @Override
    protected int getListHeight()
    {
        return rows.stream().mapToInt(o -> o.height() + 4).sum();
    }

    private int getTrashX()
    {
        return panelX + panelW - 34;
    }

    private boolean overTrash(Row row, int rowY, double mouseX, double mouseY)
    {
        return ConfigScreen.inside(mouseX, mouseY, getTrashX(), rowY + row.height() / 2 - 9, 18, 18);
    }

    @Override
    protected void renderList(GuiGraphics guiGraphics, int y, int mouseX, int mouseY)
    {
        //nothing added yet
        if (rows.isEmpty())
            ScreenUtils.centeredText(guiGraphics, font, Component.translatable("echoes.level_builder.no_restrictions"), width / 2, y + 12, ConfigScreen.TEXT_DIM, false);

        int rowY = y;
        for (Row row : rows)
        {
            //band
            ConfigScreen.rect(guiGraphics, panelX + 10, rowY, panelW - 22, row.height(), 0x0CFFFFFF);
            ScreenUtils.fill(guiGraphics, panelX + 10, rowY + 4, 2, row.height() - 8, ConfigScreen.TEXT_DIM);

            //name
            ScreenUtils.text(guiGraphics, font, row.restriction.getName(), panelX + 18, rowY + row.height() / 2 - 4, ConfigScreen.TEXT, false, NAME_W - 6);
            if (ConfigScreen.inside(mouseX, mouseY, panelX + 10, rowY, NAME_W, row.height()))
                setTooltipForNextRenderPass(row.restriction.getInfo());

            //remove
            boolean overTrash = overTrash(row, rowY, mouseX, mouseY);
            BuilderFlatButton.drawIcon(guiGraphics, "delete", getTrashX(), rowY + row.height() / 2 - 9, overTrash, ConfigScreen.ERROR);
            if (overTrash)
                setTooltipForNextRenderPass(Component.translatable("echoes.level_builder.remove"));

            //fields, can only be used while they're in view
            for (BuilderFieldBox box : row.boxes)
            {
                box.setY(rowY + 20);
                box.active = rowY + 15 >= listY && rowY + 33 <= listY + listH;
                box.render(guiGraphics, mouseX, mouseY, 0);
            }

            rowY += row.height() + 4;
        }
    }

    @Override
    protected boolean clickList(int y, double mouseX, double mouseY)
    {
        int rowY = y;
        for (int i = 0; i < rows.size(); i++)
        {
            if (overTrash(rows.get(i), rowY, mouseX, mouseY))
            {
                send(Action.REMOVE_RESTRICTION, "", "", i);
                return true;
            }

            rowY += rows.get(i).height() + 4;
        }

        return false;
    }

    @Override
    public void onClose()
    {
        //back to the level selector
        if (fromSelector)
        {
            send(Action.MY_LEVELS, "", "", 0);
            return;
        }

        //the level screen gets the new settings
        minecraft.setScreen(new BuilderLevelScreen(payload));
        send(Action.OPEN, "", "", 0);
    }

    @Override
    public void removed()
    {
        saveFields();
    }
}
