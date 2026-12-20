package com.wdiscute.echoes.blocks.anvil;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.wdiscute.echoes.ECConfig;
import com.wdiscute.echoes.Rarity;
import com.wdiscute.echoes.forgeunlocks.ForgeUnlock;
import com.wdiscute.echoes.perk.Keyword;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.upgrades.BlacksmithEntry;
import com.wdiscute.utils.InventoryManagement;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import com.wdiscute.utils.compat.JeiCompat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class GleemslateAnvilScreen extends AbstractContainerScreen<GleemslateAnvilMenu>
{
    private static final int LIST_ROWS = 6;
    private static final int ROW_HEIGHT = 26;
    private static final int IMPACT_MS = 180;

    //list scroll, in rows
    private int scroll = 0;

    //list search
    private EditBox searchBox;
    private String search = "";

    //last strike
    private long strikeMs = 0;
    //+X% popups
    private final List<Popup> popups = new ArrayList<>();
    private boolean strikeDoubled = false;
    private boolean strikeRankedUp = false;
    private boolean strikeLanded = true;
    private final List<Spark> sparks = new ArrayList<>();

    //draggable forge preview
    private boolean draggingPreview = false;
    private float previewYaw = 0;
    private float previewPitch = 0;
    private float previewWiggle = 1;
    private long lastFrameMs = 0;

    //shown temper bar fill
    private float shownFill = 0;

    public GleemslateAnvilScreen(GleemslateAnvilMenu menu, Inventory inv, Component title)
    {
        super(menu, inv, title);
        imageWidth = 300;
        imageHeight = 200;
    }

    @Override
    protected void init()
    {
        super.init();

        //opens on the last tab used
        if (menu.temperTab != GleemslateAnvilBlockEntity.temperTab)
        {
            menu.temperTab = GleemslateAnvilBlockEntity.temperTab;
            click(menu.temperTab ? 1 : 0);
        }

        searchBox = new SearchBox(leftPos + 9, topPos + 182);
        searchBox.setValue(search);
        searchBox.setResponder(o ->
        {
            search = o;
            scroll = 0;
        });
        addRenderableWidget(searchBox);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers)
    {
        //search box keeps key presses
        if (searchBox.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE)
        {
            searchBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public void onStrike(int percent, boolean doubled, boolean rankedUp)
    {
        strikeMs = System.currentTimeMillis();
        strikeDoubled = doubled;

        //popup at the new bar fill
        BlacksmithEntry.Tier next = menu.getNextTier();
        float fill = 1;
        if (!rankedUp && next != null)
            fill = Math.min(1, menu.getWeapon().getOrDefault(ECDataComponents.TEMPER_SCORE.get(), 0) / (float) Math.max(1, next.scoreNeeded()) + percent / 100f);
        popups.add(new Popup("+" + percent + "%", fill, doubled ? 0xFFE8A317 : 0xFF4F7BD9, strikeMs));
        strikeRankedUp = rankedUp;
        strikeLanded = false;

        //new rarity starts its bar from empty
        if (rankedUp)
            shownFill = 0;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick)
    {
        super.render(g, mouseX, mouseY, partialTick);

        if (menu.temperTab)
            renderTemperTooltips(g, mouseX, mouseY);
        else
            renderForgeTooltips(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY)
    {
        int x = leftPos;
        int y = topPos;

        int tabX = menu.temperTab ? x + 66 : x + 4;

        //unselected tab, tucked behind the panel
        if (menu.temperTab)
            drawTab(g, x + 4, Component.translatable("gui.echoes.gleemslate_anvil.forge"), false);
        else
            drawTab(g, x + 66, Component.translatable("gui.echoes.gleemslate_anvil.temper"), false);

        //glass background, lighter towards the top
        g.fillGradient(x, y, x + imageWidth, y + imageHeight, 0xE6F4F7FF, 0xE6DCE6FA);
        g.fillGradient(x, y, x + imageWidth, y + 60, 0x66FFFFFF, 0x00FFFFFF);

        //selected tab, opening into the panel
        drawTab(g, tabX, Component.translatable(menu.temperTab ? "gui.echoes.gleemslate_anvil.temper" : "gui.echoes.gleemslate_anvil.forge"), true);

        //white inner edge, open under the selected tab
        g.fill(x, y, tabX, y + 1, 0xFFFFFFFF);
        g.fill(tabX + 60, y, x + imageWidth, y + 1, 0xFFFFFFFF);
        g.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, 0xFFFFFFFF);
        g.fill(x, y, x + 1, y + imageHeight, 0xFFFFFFFF);
        g.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, 0xFFFFFFFF);

        drawPrismOutline(g, x, y, imageWidth, imageHeight, tabX);

        //list column and divider
        g.fill(x + 4, y + 4, x + 118, y + imageHeight - 4, 0x4DFFFFFF);
        g.fill(x + 121, y + 8, x + 122, y + imageHeight - 8, 0xFFB9C8F0);

        //search field
        g.fill(x + 5, y + 177, x + 117, y + 194, 0x99FFFFFF);
        g.renderOutline(x + 5, y + 177, 112, 17, searchBox.isFocused() ? 0xFF8FB2F0 : 0xFFB9C8F0);

        if (menu.temperTab)
            renderTemper(g, mouseX, mouseY);
        else
            renderForge(g, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY)
    {
    }

    @Override
    protected void renderSlot(GuiGraphics g, Slot slot)
    {
    }

    //
    //  ,---.
    // /  .-'  ,---.  ,--.--.  ,---.   ,---.
    // |  `-, | .-. | |  .--' | .-. | | .-. :
    // |  .-' ' '-' ' |  |    ' '-' ' \   --.
    // `--'    `---'  `--'    .`-  /   `----'
    //                        `---'

    private void renderForge(GuiGraphics g, int mouseX, int mouseY)
    {
        int x = leftPos;
        int y = topPos;
        int centerX = x + 210;
        List<ResourceLocation> entries = getEntries();

        //blueprint list, status line over the name
        for (int i = 0; i < LIST_ROWS && i + scroll < entries.size(); i++)
        {
            ResourceLocation id = entries.get(i + scroll);
            BlacksmithEntry entry = menu.getRegistry().get(id);
            if (entry == null) continue;

            int rowY = y + 7 + i * ROW_HEIGHT;
            drawRow(g, rowY, id.equals(menu.selected), mouseX, mouseY);

            ItemStack stack = entry.getBase().item().toStack();
            if (isUnlocked(id))
            {
                g.renderItem(stack, x + 10, rowY + 4);

                //name, plus a missing line without materials
                if (hasMaterials(entry.forgeCost()))
                    drawListText(g, stack.getHoverName(), x + 30, rowY + 12, 0xFF2B3550);
                else
                {
                    drawListText(g, stack.getHoverName(), x + 30, rowY + 8, 0xFF2B3550);
                    drawListText(g, Component.translatable("gui.echoes.gleemslate_anvil.missing"), x + 30, rowY + 16, 0xFF7A86A8);
                }
            }
            else
            {
                renderTinted(g, stack, x + 10, rowY + 4, 0);
                drawListText(g, Component.translatable("gui.echoes.gleemslate_anvil.locked_short"), x + 30, rowY + 8, 0xFFD0414B);
                drawListText(g, Component.literal("???"), x + 30, rowY + 16, 0xFF7A86A8);
            }
        }

        drawScrollbar(g, entries.size());

        BlacksmithEntry selected = menu.getSelectedEntry();
        drawFrame(g, centerX, y + 8, 0xFF8FB2F0);

        if (selected == null)
        {
            drawCentered(g, Component.translatable("gui.echoes.gleemslate_anvil.pick").getVisualOrderText(), centerX, y + 60, 0xFF7A86A8);
            return;
        }

        ItemStack output = BlacksmithEntry.makeStack(selected.getBase(), menu.selected);

        //locked, outline in the frame and how to unlock it
        if (!isUnlocked(menu.selected))
        {
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(centerX - 16, y + 14, 0);
            pose.scale(2, 2, 1);
            renderTinted(g, output, 0, 0, 0);
            pose.popPose();

            drawCentered(g, Component.literal("???").getVisualOrderText(), centerX, y + 60, 0xFF2B3550);
            if (!ECConfig.SHOW_FORGE_UNLOCKS.get()) return;

            //every requirement, empty ones skipped
            List<FormattedCharSequence> lines = new ArrayList<>();
            for (ForgeUnlock unlock : selected.unlocks())
            {
                if (!unlock.getDescription().getString().isEmpty())
                    lines.addAll(font.split(unlock.getDescription(), 160));
            }

            for (int i = 0; i < lines.size(); i++)
                drawCentered(g, lines.get(i), centerX, y + 74 + i * 10, 0xFF7A86A8);
            return;
        }

        //output
        long now = System.currentTimeMillis();
        float ease = 1 - (float) Math.exp(-(now - lastFrameMs) / 150.0);
        lastFrameMs = now;

        if (!draggingPreview)
        {
            previewYaw = Mth.lerp(ease, previewYaw, 0);
            previewPitch = Mth.lerp(ease, previewPitch, 0);
        }
        previewWiggle = Mth.lerp(ease, previewWiggle, draggingPreview ? 0 : 1);

        float t = now / 1000f;
        float wiggleYaw = 20 * Mth.sin(t * 1.5f) * previewWiggle;
        float bob = 1.5f * Mth.sin(t * 2) * previewWiggle;
        renderBigItem(g, output, centerX, y + 30 + bob, 2.2f, previewYaw + wiggleYaw, previewPitch);

        //name and the rarity it comes out as
        drawFittedCentered(g, output.getHoverName(), centerX, y + 60, 168, 0xFF2B3550);
        drawCentered(g, Component.translatable(Rarity.COMMON.toTranslationKeySimple()).getVisualOrderText(), centerX, y + 72, rarityColor(Rarity.COMMON));

        //cost, paid from the inventory
        boolean hasAll = drawCosts(g, menu.getForgeCost(), centerX, y + 106);

        //forge button, says when someone else is forging
        Component label = menu.isForgeBusy() ? Component.translatable("gui.echoes.gleemslate_anvil.busy") : Component.translatable("gui.echoes.gleemslate_anvil.forge");
        drawButton(g, centerX - 55, y + 172, 110, label, hasAll && !menu.isForgeBusy(), mouseX, mouseY);
    }

    private void renderForgeTooltips(GuiGraphics g, int mouseX, int mouseY)
    {
        int x = leftPos;
        int y = topPos;
        int centerX = x + 210;

        //blueprint list
        List<ResourceLocation> entries = getEntries();
        for (int i = 0; i < LIST_ROWS && i + scroll < entries.size(); i++)
        {
            ResourceLocation id = entries.get(i + scroll);
            BlacksmithEntry entry = menu.getRegistry().get(id);
            if (entry != null && isUnlocked(id) && isIn(mouseX, mouseY, x + 7, y + 7 + i * ROW_HEIGHT, 104, 24))
                g.renderTooltip(font, BlacksmithEntry.makeStack(entry.getBase(), id), mouseX, mouseY);
        }

        BlacksmithEntry selected = menu.getSelectedEntry();
        if (selected == null) return;
        if (!isUnlocked(menu.selected)) return;

        //output
        if (!draggingPreview && isIn(mouseX, mouseY, centerX - 22, y + 8, 44, 44))
            g.renderTooltip(font, BlacksmithEntry.makeStack(selected.getBase(), menu.selected), mouseX, mouseY);

        renderCostTooltips(g, menu.getForgeCost(), centerX, y + 106, mouseX, mouseY);
    }

    //
    //  ,--.
    //,-'  '-.  ,---.  ,--,--,--.  ,---.   ,---.  ,--.--.
    //'-.  .-' | .-. : |        | | .-. | | .-. : |  .--'
    //  |  |   \   --. |  |  |  | | '-' ' \   --. |  |
    //  `--'    `----' `--`--`--' |  |-'   `----' `--'
    //                            `--'

    private void renderTemper(GuiGraphics g, int mouseX, int mouseY)
    {
        int x = leftPos;
        int y = topPos;
        int centerX = x + 210;

        //weapon list, name over the rarity
        List<WeaponRow> rows = getWeaponRows();
        for (int i = 0; i < LIST_ROWS && i + scroll < rows.size(); i++)
        {
            WeaponRow row = rows.get(i + scroll);
            int rowY = y + 7 + i * ROW_HEIGHT;
            drawRow(g, rowY, isPicked(row), mouseX, mouseY);

            Utils.Duo<Rarity, ResourceLocation> rowInfo = row.stack().get(ECDataComponents.BLACKSMITH_ENTRY.get());
            g.renderItem(row.stack(), x + 10, rowY + 4);
            if (rowInfo != null)
                drawListText(g, Component.translatable(rowInfo.first().toTranslationKeySimple()), x + 30, rowY + 16, 0xFF8A8F99);
            drawListText(g, row.stack().getHoverName(), x + 30, rowY + 8, 0xFF2B3550);
        }

        if (rows.isEmpty())
            drawCentered(g, Component.translatable("gui.echoes.gleemslate_anvil.no_weapons").getVisualOrderText(), x + 61, y + 60, 0xFF7A86A8);

        drawScrollbar(g, rows.size());

        ItemStack weapon = menu.getWeapon();
        Utils.Duo<Rarity, ResourceLocation> info = weapon.get(ECDataComponents.BLACKSMITH_ENTRY.get());
        BlacksmithEntry.Tier next = menu.getNextTier();

        drawFrame(g, centerX, y + 8, info == null ? 0xFF8FB2F0 : rarityColor(info.first()));

        if (info == null)
        {
            drawCentered(g, Component.translatable("gui.echoes.gleemslate_anvil.place_weapon").getVisualOrderText(), centerX, y + 60, 0xFF7A86A8);
            drawButton(g, centerX - 55, y + 172, 110, Component.translatable("gui.echoes.gleemslate_anvil.strike"), false, mouseX, mouseY);
            return;
        }

        long since = System.currentTimeMillis() - strikeMs;
        long sinceHit = since - IMPACT_MS;

        if (!strikeLanded && sinceHit >= 0)
        {
            strikeLanded = true;
            onImpact(centerX, y + 34);
        }

        //shake and squash after the hit
        float shake = 0;
        float squash = 0;
        if (sinceHit >= 0 && sinceHit < 350)
        {
            float fade = 1 - sinceHit / 350f;
            shake = (float) Math.sin(sinceHit * 0.09) * 4 * fade * fade;
            squash = (float) Math.cos(sinceHit * 0.04) * 0.3f * fade * fade;
        }

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(centerX, y + 48, 0);
        pose.scale(1 + squash, 1 - squash, 1);
        pose.translate(-centerX, -(y + 48), 0);
        renderBigItem(g, weapon, centerX + shake, y + 30, 2.2f, 20 * (float) Math.sin(System.currentTimeMillis() / 1000.0 * 1.5), 0);
        pose.popPose();

        //white flash on the hit
        if (sinceHit >= 0 && sinceHit < 120)
            g.fill(centerX - 21, y + 9, centerX + 21, y + 51, FastColor.ARGB32.color((int) (140 * (1 - sinceHit / 120f)), 0xFFFFFFFF));

        //rarity flash on a rank up
        if (strikeRankedUp && since < 500)
            g.fill(x + 123, y + 4, x + imageWidth - 4, y + 90, FastColor.ARGB32.color((int) (150 * (1 - since / 500f)), rarityColor(info.first())));

        if (since < 550)
            renderHammer(g, centerX, y + 40, since);

        renderSparks(g);

        //name and current rarity >>> next rarity
        drawFittedCentered(g, weapon.getHoverName(), centerX, y + 60, 168, 0xFF2B3550);
        drawRarityLine(g, info.first(), next == null ? null : next.rarity(), centerX, y + 72);

        if (next == null)
        {
            List<FormattedCharSequence> lines = font.split(Component.translatable("gui.echoes.gleemslate_anvil.max_rarity"), 160);
            for (int i = 0; i < lines.size(); i++)
                drawCentered(g, lines.get(i), centerX, y + 110 + i * 10, 0xFF7A86A8);

            drawButton(g, centerX - 55, y + 172, 110, Component.translatable("gui.echoes.gleemslate_anvil.strike"), false, mouseX, mouseY);
            return;
        }

        //progress bar, eases towards the weapon's score
        float target = Mth.clamp(weapon.getOrDefault(ECDataComponents.TEMPER_SCORE.get(), 0) / (float) Math.max(1, next.scoreNeeded()), 0, 1);
        shownFill = Mth.lerp(0.15f, shownFill, target);
        g.fill(x + 130, y + 84, x + 290, y + 93, 0xFFD5DCEA);
        g.fill(x + 130, y + 84, x + 130 + Math.round(160 * shownFill), y + 93, rarityColor(next.rarity()));
        g.renderOutline(x + 129, y + 83, 162, 11, 0xFFB9C8F0);

        //progress popups
        long now = System.currentTimeMillis();
        popups.removeIf(o -> now - o.born() > 900);
        for (Popup popup : popups)
        {
            long age = now - popup.born();
            int halfWidth = font.width(popup.text()) / 2;

            //kept inside the bar
            float popupX = Mth.clamp(x + 130 + 160 * popup.fill(), x + 130 + halfWidth, x + 290 - halfWidth);
            pose.pushPose();
            pose.translate(popupX + age / 60f, y + 85, 400);
            drawCentered(g, Component.literal(popup.text()).getVisualOrderText(), 0, 0, FastColor.ARGB32.color(Math.max((int) (255 * (1 - age / 900f)), 5), popup.color()));
            pose.popPose();
        }

        //perfect strike text
        if (since < 900 && strikeDoubled)
        {
            int alpha = (int) (255 * (1 - since / 900f));
            pose.pushPose();
            pose.translate(centerX + 28, y + 30 - since / 60f, 400);
            List<FormattedCharSequence> lines = font.split(Component.translatable("gui.echoes.gleemslate_anvil.perfect_strike"), 50);
            for (int i = 0; i < lines.size(); i++)
                g.drawString(font, lines.get(i), 0, i * 10, FastColor.ARGB32.color(Math.max(alpha, 5), 0xFFE8A317), false);
            pose.popPose();
        }

        //strike stats
        drawStat(g, centerX - 40, y + 96, Component.translatable("gui.echoes.gleemslate_anvil.per_strike"), "10-30%");
        drawStat(g, centerX + 40, y + 96, Component.translatable("gui.echoes.gleemslate_anvil.progress"), Math.round(target * 100) + "%");

        //cost of one strike, paid from the inventory
        boolean hasAll = drawCosts(g, menu.getTapCost(), centerX, y + 132);

        //strike button
        Component label = Component.translatable("gui.echoes.gleemslate_anvil.strike");
        if (menu.isForgeBusy())
            label = Component.translatable("gui.echoes.gleemslate_anvil.busy");
        drawButton(g, centerX - 55, y + 172, 110, label, hasAll && !menu.isForgeBusy(), mouseX, mouseY);
    }

    private void renderTemperTooltips(GuiGraphics g, int mouseX, int mouseY)
    {
        int x = leftPos;
        int y = topPos;

        //weapon list
        List<WeaponRow> rows = getWeaponRows();
        for (int i = 0; i < LIST_ROWS && i + scroll < rows.size(); i++)
            if (isIn(mouseX, mouseY, x + 7, y + 7 + i * ROW_HEIGHT, 104, 24))
                g.renderTooltip(font, rows.get(i + scroll).stack(), mouseX, mouseY);

        //picked weapon
        if (!menu.getWeapon().isEmpty() && isIn(mouseX, mouseY, x + 188, y + 8, 44, 44))
            g.renderTooltip(font, menu.getWeapon(), mouseX, mouseY);

        //rarity names and costs
        ItemStack hovered = getTemperItemAt(mouseX, mouseY);
        if (!hovered.isEmpty())
            g.renderTooltip(font, hovered, mouseX, mouseY);
    }

    //hammer impact sounds and sparks
    private void onImpact(int hitX, int hitY)
    {
        RandomSource random = minecraft.player.getRandom();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ANVIL_USE, 1.4f + random.nextFloat() * 0.3f, 0.4f));

        if (strikeRankedUp)
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.2f, 0.8f));

        //bigger burst on a double or a rank up
        int count = 12;
        if (strikeDoubled)
            count = 20;
        if (strikeRankedUp)
            count = 30;
        long now = System.currentTimeMillis();
        for (int i = 0; i < count; i++)
        {
            //mostly upwards and to the sides
            double angle = -Math.PI * (0.05 + random.nextDouble() * 0.9);
            float speed = 70 + random.nextFloat() * 110;
            sparks.add(new Spark(hitX, hitY, (float) Math.cos(angle) * speed, (float) Math.sin(angle) * speed, 150 + random.nextInt(650), now));
        }
    }

    //sparks fly out, fall and cool from yellow to dark red
    private void renderSparks(GuiGraphics g)
    {
        long now = System.currentTimeMillis();
        sparks.removeIf(o -> now - o.born() > o.lifeMs());

        PoseStack pose = g.pose();
        for (Spark spark : sparks)
        {
            float t = (now - spark.born()) / 1000f;
            float progress = (now - spark.born()) / (float) spark.lifeMs();
            float vy = spark.vy() + 400 * t;
            float px = spark.x() + spark.vx() * t;
            float py = spark.y() + spark.vy() * t + 200 * t * t;
            float length = 3 + 5 * (1 - progress);

            pose.pushPose();
            pose.translate(px, py, 350);
            pose.mulPose(Axis.ZP.rotation((float) Math.atan2(vy, spark.vx())));
            //fades out over the second half as it reddens
            int alpha = (int) (255 * Math.min(1, (1 - progress) * 2));
            g.fill(0, 0, Math.round(-length / 2), 1, FastColor.ARGB32.color(alpha, FastColor.ARGB32.lerp(progress, 0xFFFFE066, 0xFF6B1010)));
            g.fill(Math.round(-length / 2), 0, Math.round(-length), 1, FastColor.ARGB32.color(alpha, FastColor.ARGB32.lerp(progress, 0xFFFF7A1A, 0xFF3A0808)));
            pose.popPose();
        }
    }

    //current rarity >>> next rarity, each name colored
    private void drawRarityLine(GuiGraphics g, Rarity current, Rarity next, int centerX, int y)
    {
        Component currentName = Component.translatable(current.toTranslationKeySimple());

        //max rarity only shows the current one
        if (next == null)
        {
            drawCentered(g, currentName.getVisualOrderText(), centerX, y, rarityColor(current));
            return;
        }

        Component nextName = Component.translatable(next.toTranslationKeySimple());
        int startX = getRarityLineX(current, next, centerX);
        g.drawString(font, currentName, startX, y, rarityColor(current), false);
        g.drawString(font, "  >>>  ", startX + font.width(currentName), y, 0xFFE8A317, false);
        g.drawString(font, nextName, startX + font.width(currentName) + font.width("  >>>  "), y, rarityColor(next), false);
    }

    private int getRarityLineX(Rarity current, Rarity next, int centerX)
    {
        Component currentName = Component.translatable(current.toTranslationKeySimple());
        Component nextName = Component.translatable(next.toTranslationKeySimple());
        return centerX - (font.width(currentName) + font.width("  >>>  ") + font.width(nextName)) / 2;
    }

    //rarity name or cost under the mouse on the temper tab
    private ItemStack getTemperItemAt(double mouseX, double mouseY)
    {
        int centerX = leftPos + 210;
        BlacksmithEntry entry = menu.getWeaponEntry();
        Utils.Duo<Rarity, ResourceLocation> info = menu.getWeapon().get(ECDataComponents.BLACKSMITH_ENTRY.get());
        BlacksmithEntry.Tier next = menu.getNextTier();
        if (entry == null) return ItemStack.EMPTY;
        if (info == null) return ItemStack.EMPTY;
        if (next == null) return ItemStack.EMPTY;

        //current and next rarity names
        Component currentName = Component.translatable(info.first().toTranslationKeySimple());
        Component nextName = Component.translatable(next.rarity().toTranslationKeySimple());
        int startX = getRarityLineX(info.first(), next.rarity(), centerX);
        int nextX = startX + font.width(currentName) + font.width("  >>>  ");

        if (isIn(mouseX, mouseY, startX, topPos + 71, font.width(currentName), 10))
            return BlacksmithEntry.makeStack(entry.getTier(info.first()), info.second());

        if (isIn(mouseX, mouseY, nextX, topPos + 71, font.width(nextName), 10))
            return BlacksmithEntry.makeStack(next, info.second());

        List<MaybeStack> cost = menu.getTapCost();
        for (int i = 0; i < cost.size(); i++)
            if (isIn(mouseX, mouseY, getCostX(cost.size(), i, centerX), topPos + 132, 18, 18))
                return cost.get(i).toStack();

        return ItemStack.EMPTY;
    }

    //hammer swing
    private void renderHammer(GuiGraphics g, int centerX, int centerY, long since)
    {
        float angle;
        if (since < 80)
            angle = -40 - 25 * easeOut(since / 80f);
        else if (since < IMPACT_MS)
        {
            float swing = (since - 80) / (float) (IMPACT_MS - 80);
            angle = -65 + 88 * swing * swing * swing;
        }
        else if (since < IMPACT_MS + 60)
            angle = 23 - 12 * easeOut((since - IMPACT_MS) / 60f);
        else
            angle = 11 - 51 * easeOut((since - IMPACT_MS - 60) / (float) (550 - IMPACT_MS - 60));

        //rattles for a moment after the hit
        float rattle = 0;
        if (since >= IMPACT_MS && since < IMPACT_MS + 150)
            rattle = (float) Math.sin(since * 0.5) * 1.5f * (1 - (since - IMPACT_MS) / 150f);

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(centerX - 36 + rattle, centerY + 4, 300);
        pose.mulPose(Axis.ZP.rotationDegrees(angle));
        pose.scale(1.8f, 1.8f, 1);
        g.renderItem(new ItemStack(Items.MACE), 0, -16);
        pose.popPose();
    }

    //
    //          ,--.  ,--.        ,--.
    // ,---.  ,-'  '-.|  ,---.  ,---. |  |,--.--.
    //| .-. | '-.  .-'|  .-.  || .-. :|  ||  .--'
    //' '-' '   |  |  |  | |  |\   --.|  ||  |
    // `---'    `--'  `--' `--' `----'`--'`--'
    //

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button)
    {
        if (button != 0)
            return super.mouseClicked(mouseX, mouseY, button);

        int x = leftPos;
        int y = topPos;
        int centerX = x + 210;

        //tabs
        if (isIn(mouseX, mouseY, x + 4, y - 18, 60, 18))
        {
            setTab(false);
            return true;
        }

        if (isIn(mouseX, mouseY, x + 66, y - 18, 60, 18))
        {
            setTab(true);
            return true;
        }

        if (menu.temperTab)
            return clickTemper(mouseX, mouseY, button, centerX);

        //grabbing the preview
        if (isIn(mouseX, mouseY, centerX - 22, y + 8, 44, 44) && menu.selected != null && isUnlocked(menu.selected))
        {
            draggingPreview = true;
            return true;
        }

        //blueprint list
        List<ResourceLocation> entries = getEntries();
        for (int i = 0; i < LIST_ROWS && i + scroll < entries.size(); i++)
        {
            if (isIn(mouseX, mouseY, x + 7, y + 7 + i * ROW_HEIGHT, 104, 24))
            {
                ResourceLocation id = entries.get(i + scroll);
                BlacksmithEntry entry = menu.getRegistry().get(id);
                if (entry == null) return true;
                if (id.equals(menu.selected)) return true;

                menu.selected = id;
                playSound(SoundEvents.AMETHYST_CLUSTER_HIT, 1.5f);
                click(100 + menu.getRegistry().getId(entry));
                return true;
            }
        }

        //forge
        if (isIn(mouseX, mouseY, centerX - 55, y + 172, 110, 20) && menu.selected != null && isUnlocked(menu.selected) && !menu.isForgeBusy())
        {
            playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.3f);
            click(2);
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clickTemper(double mouseX, double mouseY, int button, int centerX)
    {
        int x = leftPos;
        int y = topPos;

        //strike
        if (isIn(mouseX, mouseY, centerX - 55, y + 172, 110, 20) && menu.getNextTier() != null && !menu.isForgeBusy())
        {
            playSound(SoundEvents.AMETHYST_BLOCK_HIT, 1.2f);
            click(3);
            return true;
        }

        //weapon list
        List<WeaponRow> rows = getWeaponRows();
        for (int i = 0; i < LIST_ROWS && i + scroll < rows.size(); i++)
        {
            if (isIn(mouseX, mouseY, x + 7, y + 7 + i * ROW_HEIGHT, 104, 24))
            {
                WeaponRow row = rows.get(i + scroll);
                if (isPicked(row)) return true;

                menu.weaponSlot = row.inventorySlot();
                shownFill = 0;
                playSound(SoundEvents.AMETHYST_CLUSTER_HIT, 1.5f);
                click(1000 + row.inventorySlot());
                return true;
            }
        }

        //rarity names and costs open their jei page
        ItemStack clicked = getTemperItemAt(mouseX, mouseY);
        if (!clicked.isEmpty() && ModList.get().isLoaded("jei"))
        {
            JeiCompat.displayRecipes(clicked);
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY)
    {
        if (!draggingPreview)
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);

        previewYaw += (float) dragX * 3;
        previewPitch = Mth.clamp(previewPitch + (float) dragY * 3, -90, 90);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button)
    {
        if (!draggingPreview)
            return super.mouseReleased(mouseX, mouseY, button);

        //unwinds the shortest way back to the front
        draggingPreview = false;
        previewYaw = Mth.wrapDegrees(previewYaw);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)
    {
        //list
        if (isIn(mouseX, mouseY, leftPos + 4, topPos + 4, 114, LIST_ROWS * ROW_HEIGHT))
        {
            int size = menu.temperTab ? getWeaponRows().size() : getEntries().size();
            scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, Math.max(0, size - LIST_ROWS));
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void setTab(boolean temper)
    {
        if (menu.temperTab == temper) return;
        menu.temperTab = temper;
        GleemslateAnvilBlockEntity.temperTab = temper;
        scroll = 0;
        playSound(SoundEvents.COPPER_BULB_TURN_ON, 1.4f);
        click(temper ? 1 : 0);
        rebuildWidgets();
    }

    private void playSound(SoundEvent sound, float pitch)
    {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
    }

    private void click(int id)
    {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    //unlocked first, locked hidden while searching
    private List<ResourceLocation> getEntries()
    {
        Registry<BlacksmithEntry> registry = menu.getRegistry();
        List<ResourceLocation> unlocked = new ArrayList<>();
        List<ResourceLocation> locked = new ArrayList<>();
        String query = search.toLowerCase(Locale.ROOT);

        for (BlacksmithEntry entry : registry)
        {
            ResourceLocation id = registry.getKey(entry);

            if (isUnlocked(id) && matchesSearch(BlacksmithEntry.makeStack(entry.getBase(), id), query))
                unlocked.add(id);
            else if (!isUnlocked(id) && query.isEmpty())
                locked.add(id);
        }

        unlocked.addAll(locked);
        return unlocked;
    }

    //searches name, perks and keywords
    private static boolean matchesSearch(ItemStack stack, String query)
    {
        if (query.isEmpty()) return true;

        StringBuilder text = new StringBuilder(stack.getHoverName().getString());
        for (PerkInstance perk : stack.getOrDefault(ECDataComponents.PERKS.get(), List.<PerkInstance>of()))
        {
            Component title = perk.perk().getTitle(stack, perk);
            if (title != null)
                text.append(' ').append(title.getString());

            for (Component line : perk.perk().getDescription(stack, perk))
                text.append(' ').append(line.getString());

            for (Keyword keyword : perk.perk().getKeywords(stack, perk))
                text.append(' ').append(keyword.name().getString());
        }

        return text.toString().toLowerCase(Locale.ROOT).contains(query);
    }

    //main hand, armor, offhand, then the rest of the inventory
    private List<WeaponRow> getWeaponRows()
    {
        List<WeaponRow> rows = new ArrayList<>();
        String query = search.toLowerCase(Locale.ROOT);

        Inventory inv = minecraft.player.getInventory();

        //main hand
        addWeaponRow(rows, inv, inv.selected, query);

        //armor from head to feet, then offhand
        for (int i = 39; i >= 36; i--)
            addWeaponRow(rows, inv, i, query);
        addWeaponRow(rows, inv, 40, query);

        //rest of the inventory
        for (int i = 0; i < 36; i++)
            if (i != inv.selected)
                addWeaponRow(rows, inv, i, query);

        return rows;
    }

    private void addWeaponRow(List<WeaponRow> rows, Inventory inv, int slot, String query)
    {
        ItemStack stack = inv.getItem(slot);
        if (!stack.has(ECDataComponents.BLACKSMITH_ENTRY.get())) return;

        if (stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query))
            rows.add(new WeaponRow(stack, slot));
    }

    private boolean isPicked(WeaponRow row)
    {
        return menu.weaponSlot != null && menu.weaponSlot == row.inventorySlot();
    }

    private boolean isUnlocked(ResourceLocation id)
    {
        return BlacksmithEntry.isUnlocked(minecraft.player, id);
    }

    private boolean hasMaterials(List<MaybeStack> cost)
    {
        return minecraft.player.hasInfiniteMaterials() || InventoryManagement.hasEnoughItems(cost, minecraft.player.getInventory());
    }

    private static int getCostX(int count, int index, int centerX)
    {
        return centerX - ((count - 1) * 40 + 18) / 2 + index * 40;
    }

    private static float easeOut(float t)
    {
        return 1 - (1 - t) * (1 - t);
    }

    //edit box drawn without text shadows
    private class SearchBox extends EditBox
    {
        public SearchBox(int x, int y)
        {
            super(font, x, y, 104, 16, Component.translatable("gui.echoes.gleemslate_anvil.search"));
            setBordered(false);
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick)
        {
            String value = getValue();

            if (value.isEmpty() && !isFocused())
            {
                g.drawString(font, getMessage(), getX(), getY(), 0xFF9AA3B8, false);
                return;
            }

            //shows the end of the text when it doesn't fit
            String shown = font.plainSubstrByWidth(value, getWidth() - 4, true);
            int hidden = value.length() - shown.length();
            g.drawString(font, shown, getX(), getY(), 0xFF2B3550, false);

            //blinking cursor
            if (isFocused() && System.currentTimeMillis() / 500 % 2 == 0)
            {
                int cursorX = getX() + font.width(shown.substring(0, Math.max(0, getCursorPosition() - hidden)));
                g.fill(cursorX, getY() - 1, cursorX + 1, getY() + 9, 0xFF2B3550);
            }
        }
    }

    private record Spark(float x, float y, float vx, float vy, int lifeMs, long born)
    {
    }

    private record Popup(String text, float fill, int color, long born)
    {
    }

    private record WeaponRow(ItemStack stack, int inventorySlot)
    {
    }

    private static boolean isIn(double mouseX, double mouseY, int x, int y, int width, int height)
    {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private static int rarityColor(Rarity rarity)
    {
        return switch (rarity)
        {
            case COMMON -> 0xFF8C93A3;
            case UNCOMMON -> 0xFF5BD46A;
            case RARE -> 0xFF5D8FD4;
            case EPIC -> 0xFFB45DF0;
            case LEGENDARY -> 0xFFF0B43C;
            case UNIQUE -> 0xFFF05D5D;
        };
    }

    //
    //     ,--.                        ,--.
    //  ,-|  | ,--.--.  ,--,--. ,--.   ,--. `--' ,--,--,   ,---.
    // ' .-. | |  .--' ' ,-.  | |  |.'.|  | ,--. |      \ | .-. |
    // \ `-' | |  |    \ '-'  | |   .'.   | |  | |  ||  | ' '-' '
    //  `---'  `--'     `--`--' '--'   '--' `--' `--''--' .`-  /
    //                                                    `---'

    //animated prisma outline around the panel and selected tab
    private static void drawPrismOutline(GuiGraphics g, int x, int y, int width, int height, int tabX)
    {
        int left = x - 1;
        int top = y - 1;
        int right = x + width;
        int bottom = y + height;
        int tabTop = y - 19;
        int tabLeft = tabX - 1;
        int tabRight = tabX + 60;

        int perimeter = 2 * (right - left) + 2 * (bottom - top) + 2 * (top - tabTop);
        float shift = System.currentTimeMillis() % 4000 / 4000f;

        int length = drawPrismLine(g, left, top, tabLeft, top, 0, perimeter, shift);
        length = drawPrismLine(g, tabLeft, top, tabLeft, tabTop, length, perimeter, shift);
        length = drawPrismLine(g, tabLeft, tabTop, tabRight, tabTop, length, perimeter, shift);
        length = drawPrismLine(g, tabRight, tabTop, tabRight, top, length, perimeter, shift);
        length = drawPrismLine(g, tabRight, top, right, top, length, perimeter, shift);
        length = drawPrismLine(g, right, top, right, bottom, length, perimeter, shift);
        length = drawPrismLine(g, right, bottom, left, bottom, length, perimeter, shift);
        drawPrismLine(g, left, bottom, left, top, length, perimeter, shift);
    }

    //straight line of the prisma outline, returns the length drawn so far
    private static int drawPrismLine(GuiGraphics g, int x1, int y1, int x2, int y2, int length, int perimeter, float shift)
    {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        int stepX = Integer.signum(x2 - x1);
        int stepY = Integer.signum(y2 - y1);

        for (int i = 0; i < steps; i++)
        {
            int px = x1 + stepX * i;
            int py = y1 + stepY * i;
            g.fill(px, py, px + 1, py + 1, prismColor((length + i) / (float) perimeter + shift));
        }

        return length + steps;
    }

    //lavender, blue, cyan, pink, looping
    private static int prismColor(float t)
    {
        int[] colors = {0xFFBEB0EB, 0xFF8FB2F0, 0xFF8FE3F0, 0xFFF0B0D8};
        float scaled = t % 1 * colors.length;
        int index = (int) scaled;
        return FastColor.ARGB32.lerp(scaled - index, colors[index % colors.length], colors[(index + 1) % colors.length]);
    }

    //tab above the panel
    private void drawTab(GuiGraphics g, int x, Component label, boolean selected)
    {
        int y = topPos - 18;

        if (selected)
        {
            g.fill(x, y, x + 60, topPos, 0xE6F4F7FF);
            g.fill(x, y, x + 60, topPos, 0x66FFFFFF);
            g.fill(x, y, x + 60, y + 1, 0xFFFFFFFF);
            g.fill(x, y, x + 1, topPos, 0xFFFFFFFF);
            g.fill(x + 59, y, x + 60, topPos, 0xFFFFFFFF);
            drawCentered(g, label.getVisualOrderText(), x + 30, y + 6, 0xFF2B3550);
        }
        else
        {
            g.fill(x, y + 2, x + 60, topPos, 0x99DCE6FA);
            g.renderOutline(x, y + 2, 60, 17, 0xFFB9C8F0);
            drawCentered(g, label.getVisualOrderText(), x + 30, y + 7, 0xFF7A86A8);
        }
    }

    //list row background, highlighted when selected or hovered
    private void drawRow(GuiGraphics g, int rowY, boolean selected, int mouseX, int mouseY)
    {
        int x = leftPos;
        boolean hovered = isIn(mouseX, mouseY, x + 7, rowY, 104, 24);
        int color = 0x80FFFFFF;
        if (hovered)
            color = 0xCCE8EFFD;
        if (selected)
            color = 0xFFCFDDFB;
        g.fill(x + 7, rowY, x + 111, rowY + 24, color);
        if (selected)
            g.renderOutline(x + 7, rowY, 104, 24, 0xFF8FB2F0);

        //icon slot
        drawSlot(g, x + 9, rowY + 3);
    }

    //scrollbar when the list doesn't fit
    private void drawScrollbar(GuiGraphics g, int size)
    {
        if (size <= LIST_ROWS) return;

        int x = leftPos;
        int y = topPos;
        int trackHeight = LIST_ROWS * ROW_HEIGHT - 2;
        int thumbY = y + 7 + (trackHeight - 27) * scroll / (size - LIST_ROWS);
        g.fill(x + 113, y + 7, x + 115, y + 7 + trackHeight, 0x66FFFFFF);
        g.fill(x + 113, thumbY, x + 115, thumbY + 27, 0xFF8FB2F0);
    }

    //framed spot the item sits in at the top of the right side
    private static void drawFrame(GuiGraphics g, int centerX, int y, int color)
    {
        g.fill(centerX - 22, y, centerX + 22, y + 44, 0x99FFFFFF);
        g.renderOutline(centerX - 23, y - 1, 46, 46, 0xFFFFFFFF);
        g.renderOutline(centerX - 22, y, 44, 44, color);
    }

    //muted label over a value, centered
    private void drawStat(GuiGraphics g, int centerX, int y, Component label, String value)
    {
        drawCentered(g, label.getVisualOrderText(), centerX, y, 0xFF7A86A8);
        drawCentered(g, Component.literal(value).getVisualOrderText(), centerX, y + 10, 0xFF2B3550);
    }

    private static void drawSlot(GuiGraphics g, int x, int y)
    {
        g.fill(x, y, x + 18, y + 18, 0x99FFFFFF);
        g.renderOutline(x, y, 18, 18, 0xFFB9C8F0);
    }

    //cost icons with how many the player has, true when they have all of it
    private boolean drawCosts(GuiGraphics g, List<MaybeStack> cost, int centerX, int y)
    {
        boolean hasAll = true;

        for (int i = 0; i < cost.size(); i++)
        {
            int x = getCostX(cost.size(), i, centerX);
            ItemStack stack = cost.get(i).toStack();
            int has = minecraft.player.getInventory().countItem(stack.getItem());
            int needed = cost.get(i).count();

            drawSlot(g, x, y);
            if (has >= needed)
                g.renderItem(stack, x + 1, y + 1);
            else
                renderTinted(g, stack, x + 1, y + 1, 0.35f);

            drawCentered(g, Component.literal(has + "/" + needed).getVisualOrderText(), x + 9, y + 20, has >= needed ? 0xFF2E9E5B : 0xFFD0414B);

            //free in creative
            if (has < needed && !minecraft.player.hasInfiniteMaterials())
                hasAll = false;
        }

        return hasAll;
    }

    private void renderCostTooltips(GuiGraphics g, List<MaybeStack> cost, int centerX, int y, int mouseX, int mouseY)
    {
        for (int i = 0; i < cost.size(); i++)
            if (isIn(mouseX, mouseY, getCostX(cost.size(), i, centerX), y, 18, 18))
                g.renderTooltip(font, cost.get(i).toStack(), mouseX, mouseY);
    }

    private void drawButton(GuiGraphics g, int x, int y, int width, Component label, boolean active, int mouseX, int mouseY)
    {
        boolean hovered = active && isIn(mouseX, mouseY, x, y, width, 20);
        int color = 0xFFD5DCEA;
        if (active)
            color = 0xFF8FB2F0;
        if (hovered)
            color = 0xFFA9C6F7;
        g.fill(x, y, x + width, y + 20, color);
        g.renderOutline(x, y, width, 20, active ? 0xFFFFFFFF : 0xFFB9C8F0);

        if (active)
            g.drawCenteredString(font, label, x + width / 2, y + 6, 0xFFFFFFFF);
        else
            drawCentered(g, label.getVisualOrderText(), x + width / 2, y + 6, 0xFF9AA3B8);
    }

    //text shrunk to fit the width
    private void drawFitted(GuiGraphics g, Component text, int x, int y, int maxWidth, int color)
    {
        int textWidth = font.width(text);
        if (textWidth <= maxWidth)
        {
            g.drawString(font, text, x, y, color, false);
            return;
        }

        float scale = maxWidth / (float) textWidth;
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y + 4 * (1 - scale), 0);
        pose.scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        pose.popPose();
    }

    //list row text, 0.75 scale or smaller to fit
    private void drawListText(GuiGraphics g, Component text, int x, int y, int color)
    {
        float scale = Math.min(0.75f, 78f / font.width(text));
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y - 4 * scale, 0);
        pose.scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        pose.popPose();
    }

    //centered single line, shrunk down to fit the width
    private void drawFittedCentered(GuiGraphics g, Component text, int centerX, int y, int maxWidth, int color)
    {
        int width = Math.min(font.width(text), maxWidth);
        drawFitted(g, text, centerX - width / 2, y, maxWidth, color);
    }

    //centered text without a shadow
    private void drawCentered(GuiGraphics g, FormattedCharSequence text, int x, int y, int color)
    {
        g.drawString(font, text, x - font.width(text) / 2, y, color, false);
    }

    //item drawn darkened, 0 brightness is a black outline
    private static void renderTinted(GuiGraphics g, ItemStack stack, int x, int y, float brightness)
    {
        g.flush();
        RenderSystem.setShaderColor(brightness, brightness, brightness, 1);
        g.renderItem(stack, x, y);
        g.flush();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private void renderBigItem(GuiGraphics g, ItemStack stack, float centerX, float centerY, float scale, float yaw, float pitch)
    {
        BakedModel model = minecraft.getItemRenderer().getModel(stack, minecraft.level, minecraft.player, 0);
        PoseStack pose = g.pose();

        pose.pushPose();
        pose.translate(centerX, centerY, 150);
        pose.scale(16 * scale, -16 * scale, 16 * scale);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));

        //posed like its inventory icon, lit like an entity
        Lighting.setupForEntityInInventory();
        minecraft.getItemRenderer().render(stack, ItemDisplayContext.GUI, false, pose, g.bufferSource(),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, model);
        g.flush();
        Lighting.setupFor3DItems();

        pose.popPose();
    }
}
