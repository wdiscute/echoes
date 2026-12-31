package com.wdiscute.echoes.builder.client;

import com.wdiscute.echoes.builder.BuilderFiles;
import com.wdiscute.echoes.builder.BuilderReport;
import com.wdiscute.echoes.network.ECCBBuilderLevelPayload;
import com.wdiscute.echoes.network.ECSBBuilderActionPayload;
import com.wdiscute.echoes.network.ECSBBuilderActionPayload.Action;
import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class BuilderLevelScreen extends BuilderScreen
{
    public static final int READY = 0xFF6BE58A;
    private static final int DEPTH_W = 62;

    record CheckRow(List<FormattedCharSequence> lines, int color, @Nullable BuilderReport.Check check)
    {
        int height()
        {
            return lines.size() * 10 + 8;
        }

        boolean canGoTo()
        {
            return check != null && check.pos().isPresent();
        }
    }

    final ECCBBuilderLevelPayload payload;
    final List<CheckRow> checks = new ArrayList<>();
    String name;
    //null when not renaming
    @Nullable BuilderTextBox nameBox = null;
    boolean overTitle = false;
    int depth;
    int depthX;

    public BuilderLevelScreen(ECCBBuilderLevelPayload payload)
    {
        super(Component.translatable("echoes.level_builder"), 420, 320);
        this.subtitle = title;
        this.payload = payload;
        this.depth = payload.settings().depth();
        this.name = payload.level().name();
    }

    //name of the level, underlined when it can be clicked
    @Override
    public Component getTitle()
    {
        if (nameBox != null) return Component.empty();
        return Component.literal(name).withStyle(o -> o.withUnderlined(overTitle));
    }

    @Override
    protected void init()
    {
        finishRename();
        super.init();
        boolean errors = payload.checks().stream().anyMatch(BuilderReport.Check::error);

        //level selector
        addTopButton(Component.translatable("echoes.level_builder.level_selector"), () -> send(Action.MY_LEVELS, 0));

        //settings
        BuilderFlatButton settings = addRenderableWidget(new BuilderFlatButton(Component.translatable("echoes.level_builder.settings"), false, panelX + 7, panelY + 7, 18,
                () -> openScreen(new BuilderSettingsScreen(payload))));
        settings.icon = "settings";
        settings.setTooltip(tooltip("settings"));
        titleX += 20;
        titleW -= 20;

        //playtest and its depth
        BuilderFlatButton playtest = addFooterButton(Component.translatable("echoes.level_builder.playtest"), true, () -> sendAndClose(Action.PLAYTEST));
        playtest.setTooltip(tooltip("playtest"));
        playtest.active = !errors;
        addFooterButton(Component.literal("+"), false, () -> changeDepth(1));
        depthX = footerX - 2 - DEPTH_W;
        footerX = depthX + 4;
        addFooterButton(Component.literal("-"), false, () -> changeDepth(-1));

        //export
        BuilderFlatButton export = addLeftFooterButton(Component.translatable("echoes.level_builder.export"), false, () -> send(Action.EXPORT, 0));
        export.setTooltip(tooltip("export"));
        export.active = !errors && payload.level().beaten();

        //auto-sculk
        addLeftFooterButton(Component.translatable("echoes.level_builder.pairs"), false, () -> openScreen(new BuilderPairsScreen(payload))).setTooltip(tooltip("pairs"));

        //save to mod, development only
        if (BuilderFiles.canSaveToMod())
            addLeftFooterButton(Component.translatable("echoes.level_builder.save_to_mod"), false, () -> sendAndClose(Action.SAVE_TO_MOD)).setTooltip(tooltip("save_to_mod"));

        //checks
        listY = panelY + 54;
        listH = panelH - 54 - 34;
        checks.clear();
        if (!payload.level().beaten())
            addCheck(Component.translatable("echoes.level_builder.check.not_beaten"), ConfigScreen.ERROR, null);
        for (BuilderReport.Check check : payload.checks())
            addCheck(check.text(), check.error() ? ConfigScreen.ERROR : 0xFFFFC857, check);
        if (checks.isEmpty())
            addCheck(Component.translatable("echoes.level_builder.check.ready"), READY, null);
    }

    //the new screen gets the level again with what was just typed
    private void openScreen(BuilderScreen screen)
    {
        minecraft.setScreen(screen);
        send(Action.OPEN, 0);
    }

    private void addCheck(Component text, int color, @Nullable BuilderReport.Check check)
    {
        checks.add(new CheckRow(font.split(text, panelW - 42), color, check));
    }

    private void changeDepth(int amount)
    {
        depth = Mth.clamp(depth + amount, 0, 100);
        send(Action.SET_DEPTH, depth);
    }

    private void send(Action action, long value)
    {
        finishRename();
        PacketDistributor.sendToServer(new ECSBBuilderActionPayload(action, payload.level().uuid(), value));
    }

    private void sendAndClose(Action action)
    {
        send(action, 0);
        onClose();
    }

    private void startRename()
    {
        subtitle = null;
        nameBox = addRenderableWidget(new BuilderTextBox(font, titleX - 5, panelY + 7, titleW + 5, Component.translatable("echoes.level_builder.name")));
        nameBox.setValue(name);
        setFocused(nameBox);
    }

    private void stopRename()
    {
        removeWidget(nameBox);
        setFocused(null);
        nameBox = null;
        subtitle = title;
    }

    //saves the typed name
    private void finishRename()
    {
        if (nameBox == null) return;

        String newName = nameBox.getValue().strip();
        stopRename();
        if (newName.isEmpty()) return;
        if (newName.equals(name)) return;

        name = newName;
        PacketDistributor.sendToServer(new ECSBBuilderActionPayload(Action.RENAME, payload.level().uuid(), name, "", 0));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button)
    {
        //clicking anywhere else saves the name
        if (nameBox != null && !nameBox.clicked(mouseX, mouseY))
            finishRename();

        if (nameBox == null && button == 0 && isOverTitle(mouseX, mouseY))
        {
            ConfigScreen.playClick();
            startRename();
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers)
    {
        if (nameBox != null && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER))
        {
            finishRename();
            return true;
        }

        //escape keeps the old name
        if (nameBox != null && keyCode == GLFW.GLFW_KEY_ESCAPE)
        {
            stopRename();
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean isOverTitle(double mouseX, double mouseY)
    {
        return ConfigScreen.inside(mouseX, mouseY, titleX - 4, panelY + 5, Math.min(font.width(name), titleW) + 8, 13);
    }

    @Override
    protected void renderPanel(GuiGraphics guiGraphics, int mouseX, int mouseY)
    {
        //click to rename
        overTitle = nameBox == null && isOverTitle(mouseX, mouseY);
        if (overTitle)
            setTooltipForNextRenderPass(Component.translatable("echoes.level_builder.rename"));

        //size
        Component size = Component.translatable("echoes.level_builder.size", payload.size().getX(), payload.size().getY(), payload.size().getZ());
        ScreenUtils.text(guiGraphics, font, size, panelX + 12, panelY + 40, ConfigScreen.TEXT_DIM, false);

        //depth
        ConfigScreen.rect(guiGraphics, depthX, panelY + panelH - 24, DEPTH_W, 18, ConfigScreen.FIELD);
        ScreenUtils.centeredText(guiGraphics, font, Component.translatable("echoes.level_builder.depth", depth), depthX + DEPTH_W / 2, panelY + panelH - 19, ConfigScreen.TEXT, false);
    }

    @Override
    protected int getListHeight()
    {
        return checks.stream().mapToInt(o -> o.height() + 2).sum();
    }

    @Override
    protected void renderList(GuiGraphics guiGraphics, int y, int mouseX, int mouseY)
    {
        int rowY = y;
        for (CheckRow row : checks)
        {
            //band, only clickable ones light up
            boolean hovered = row.canGoTo() && ConfigScreen.inside(mouseX, mouseY, panelX + 10, rowY, panelW - 22, row.height());
            ConfigScreen.rect(guiGraphics, panelX + 10, rowY, panelW - 22, row.height(), hovered ? 0x16FFFFFF : 0x0CFFFFFF);
            ScreenUtils.fill(guiGraphics, panelX + 10, rowY + 3, 2, row.height() - 6, row.color);

            for (int i = 0; i < row.lines.size(); i++)
                guiGraphics.drawString(font, row.lines.get(i), panelX + 18, rowY + 5 + i * 10, ConfigScreen.TEXT, false);

            if (hovered)
                setTooltipForNextRenderPass(Component.translatable("echoes.level_builder.go_to"));

            rowY += row.height() + 2;
        }
    }

    @Override
    protected boolean clickList(int y, double mouseX, double mouseY)
    {
        int rowY = y;
        for (CheckRow row : checks)
        {
            if (row.canGoTo() && ConfigScreen.inside(mouseX, mouseY, panelX + 10, rowY, panelW - 22, row.height()))
            {
                send(Action.GO_TO, row.check.pos().get().asLong());
                onClose();
                return true;
            }

            rowY += row.height() + 2;
        }

        return false;
    }

    @Override
    public void removed()
    {
        finishRename();
    }
}
