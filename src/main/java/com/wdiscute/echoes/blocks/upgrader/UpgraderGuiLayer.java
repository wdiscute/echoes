package com.wdiscute.echoes.blocks.upgrader;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.Rarity;
import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.libtooltips.Tooltips;
import com.wdiscute.utils.InventoryManagement;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.ScreenUtils;
import com.wdiscute.utils.Utils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;

public class UpgraderGuiLayer implements LayeredDraw.Layer
{
    //perk values are drawn white, upgraded ones on the next item are drawn in this color instead
    private static final TextColor VALUE_COLOR = TextColor.fromLegacyFormat(ChatFormatting.WHITE);
    private static final ChatFormatting UPGRADED_COLOR = ChatFormatting.GREEN;

    @Override
    public void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker)
    {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        if (Minecraft.getInstance().options.hideGui) return;

        if (!(Minecraft.getInstance().hitResult instanceof BlockHitResult hitResult)) return;
        if (hitResult.getType() != HitResult.Type.BLOCK) return;

        BlockState blockState = player.level().getBlockState(hitResult.getBlockPos());
        if (!blockState.is(ECBlocks.UPGRADER)) return;
        if (!(player.level().getBlockEntity(hitResult.getBlockPos()) instanceof UpgraderBlockEntity dbe)) return;
        if (dbe.item == null) return;

        int width = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int height = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        Font font = Minecraft.getInstance().font;

        //current item
        ItemStack stack = dbe.item.toStack();
        List<PerkInstance> perks = stack.getOrDefault(ECDataComponents.PERKS, List.of());

        //current item draws its perks like the hover tooltip, stats first then abilities with their details
        List<MutableComponent> perkComps = new ArrayList<>();
        List<MutableComponent> abilities = new ArrayList<>();
        for (PerkInstance perkInstance : perks)
        {
            perkComps.addAll(perkInstance.perk().getStatLines(stack, perkInstance));
            abilities.addAll(perkInstance.perk().getAbilityLines(stack, perkInstance, true));
        }
        perkComps.addAll(abilities);

        Rarity rarity = stack.getOrDefault(ECDataComponents.TRADE_INFO.get(), new Utils.Duo<>(Rarity.COMMON, Echoes.MISSINGNO)).first();
        renderPanel(guiGraphics, font, player, dbe, stack, rarity, perkComps, width / 2 - 220, -150);

        //
        //                              ,--.       ,--.   ,--.
        //,--,--,   ,---.  ,--.  ,--. ,-'  '-.     `--' ,-'  '-.  ,---.  ,--,--,--.
        //|      \ | .-. :  \  `'  /  '-.  .-'     ,--. '-.  .-' | .-. : |        |
        //|  ||  | \   --.  /  /.  \    |  |       |  |   |  |   \   --. |  |  |  |
        //`--''--'  `----' '--'  '--'   `--'       `--'   `--'    `----' `--`--`--'
        //

        if (dbe.nextItem == null) return;

        ItemStack nextStack = dbe.nextItem.item().toStack();
        List<PerkInstance> nextPerks = nextStack.getOrDefault(ECDataComponents.PERKS, List.of());

        //next item colors every value that changed from the current item, new perks are fully colored
        List<MutableComponent> nextPerkComps = new ArrayList<>();
        List<MutableComponent> nextAbilities = new ArrayList<>();
        for (PerkInstance nextInstance : nextPerks)
        {
            List<String> oldValues = new ArrayList<>();
            PerkInstance oldInstance = perks.stream().filter(o -> o.perk() == nextInstance.perk()).findFirst().orElse(null);
            if (oldInstance != null)
                for (MutableComponent line : getPerkLines(stack, oldInstance))
                    collectValues(line, oldValues);

            //compare the whole perk in one go, then split it back into stats and abilities
            int[] index = {0};
            int statCount = nextInstance.perk().getStatLines(nextStack, nextInstance).size();
            List<MutableComponent> lines = getPerkLines(nextStack, nextInstance);
            for (int i = 0; i < lines.size(); i++)
            {
                MutableComponent colored = colorUpgrades(lines.get(i), oldValues, index);
                if (i < statCount)
                    nextPerkComps.add(colored);
                else
                    nextAbilities.add(colored);
            }
        }
        nextPerkComps.addAll(nextAbilities);

        renderPanel(guiGraphics, font, player, dbe, nextStack, dbe.nextItem.rarity(), nextPerkComps, width / 2 + 80, 150);

        //
        //                         ,--.
        // ,---.  ,---.   ,---.  ,-'  '-.
        //| .--' | .-. | (  .-'  '-.  .-'
        //\ `--. ' '-' ' .-'  `)   |  |
        // `---'  `---'  `----'    `--'
        //

        List<MaybeStack> cost = dbe.nextItem.cost();

        int x = width / 2 - 70;
        int y = height / 2 + 40;

        //render background, starts above the title so it's covered too
        ScreenUtils.fill(guiGraphics, width / 2 - 60, y - 8, 120, 18 + cost.size() * 16, 0x66000000);

        //"Upgrade Cost"
        ScreenUtils.centeredText(guiGraphics, font, Component.literal("Upgrade Cost").withStyle(ChatFormatting.BOLD).withStyle(ChatFormatting.DARK_AQUA),
                width / 2, y - 4, 0xffffffff, true);

        //render costs
        for (int i = 0; i < cost.size(); i++)
        {
            ItemStack costStack = cost.get(i).toStack();

            boolean hasEnough = InventoryManagement.hasEnoughItems(List.of(cost.get(i)), player.getInventory());

            ScreenUtils.text(guiGraphics, font, MutableComponent.create(costStack.getHoverName().getContents()).append(" x" + costStack.getCount()),
                    x + 30, y + 10 + i * 16, hasEnough ? 0xff20a347 : 0xffb74646);
            ScreenUtils.item(guiGraphics, costStack, x + 20, y + 14 + i * 16, guiGraphics.pose(), 1f);
        }
    }

    //draws one item card: name, rarity, spinning item and the perk lines below it
    private static void renderPanel(GuiGraphics guiGraphics, Font font, LocalPlayer player, UpgraderBlockEntity dbe, ItemStack stack, Rarity rarity,
                                    List<MutableComponent> perkComps, int x, int itemXOffset)
    {
        int height = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        int y = height / 2 - 120;

        long time = System.currentTimeMillis() + dbe.timeOffset;
        int max = 10;
        int min = 40;
        float speed = 0.3f;

        //wrap perk lines so long ones stay inside the panel
        List<FormattedCharSequence> perkLines = new ArrayList<>();
        for (MutableComponent comp : perkComps)
            perkLines.addAll(font.split(comp, 130));

        //render background
        guiGraphics.fill(x, y, x + 140, height / 2 + 18 + perkLines.size() * 11, 0x66000000);

        //Item Name
        ScreenUtils.centeredText(guiGraphics, font, stack.getHoverName(),
                x + 70, y + 6, 0xffffffff, true);

        //rarity
        ScreenUtils.centeredText(guiGraphics,
                font, Tooltips.resolveTagsToComponentFromTranslationKey(rarity.toTranslationKey()).withStyle(ChatFormatting.BOLD),
                x + 70, y + 18, 0xffffffff, true);

        //render item
        double seconds = 5;
        double interval = 600;

        if (player.getGameProfile().getName().equals("Klmbe"))
        {
            seconds = 1;
            interval = 1;
        }

        //spinny code generated by <user> not chatgpt
        //chatgpt had no say in this code it was all me and my amazing math skills
        //Don't forget to replace the text <user> with your username! Is there anything else I can help with? 😊
        long duration = (long) (seconds * 1000);
        long cycle = (long) (interval * 1000);
        long phase = time % cycle;
        double t = phase / (double) duration;
        t = t * t * t * (t * (6 * t - 15) + 10);
        float value = phase < duration ? (float) (360.0 * t) : 0f;

        renderItem(guiGraphics, stack,
                value + 150,
                (float) (-30 + 25 * (Math.sin(time / 1000.0 * 0.4f) + 1) / 2),
                (float) (min + (max - min) * (Math.sin(time / 1000.0 * speed) + 1) / 2),
                itemXOffset, -50, 4f);

        //render perks
        for (int i = 0; i < perkLines.size(); i++)
        {
            FormattedCharSequence line = perkLines.get(i);
            guiGraphics.drawString(font, line, x + 70 - font.width(line) / 2, y + 128 + i * 11, 0xffffffff, true);
        }
    }

    //same lines the hover tooltip shows for this perk, with ability details always on
    private static List<MutableComponent> getPerkLines(ItemStack stack, PerkInstance instance)
    {
        List<MutableComponent> lines = new ArrayList<>(instance.perk().getStatLines(stack, instance));
        lines.addAll(instance.perk().getAbilityLines(stack, instance, true));
        return lines;
    }

    //collects the text of every value (white part) of a perk line, in order
    private static void collectValues(Component comp, List<String> values)
    {
        if (VALUE_COLOR.equals(comp.getStyle().getColor()))
            values.add(MutableComponent.create(comp.getContents()).getString());

        for (Component sibling : comp.getSiblings())
            collectValues(sibling, values);
    }

    //copy of a perk line where every value that differs from the same spot on the current item gets the upgraded color
    private static MutableComponent colorUpgrades(Component comp, List<String> oldValues, int[] index)
    {
        MutableComponent copy = MutableComponent.create(comp.getContents()).setStyle(comp.getStyle());

        if (VALUE_COLOR.equals(comp.getStyle().getColor()))
        {
            String text = copy.getString();
            boolean unchanged = index[0] < oldValues.size() && oldValues.get(index[0]).equals(text);
            if (!unchanged)
                copy.withStyle(UPGRADED_COLOR);

            index[0]++;
        }

        for (Component sibling : comp.getSiblings())
            copy.append(colorUpgrades(sibling, oldValues, index));

        return copy;
    }

    public static void renderItem(GuiGraphics guiGraphics, ItemStack stack, float rotY, float rotX, float rotZ, int xOffset, int yOffset, float scale)
    {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;

        if (player == null || minecraft.level == null || stack.isEmpty())
            return;

        PoseStack poseStack = guiGraphics.pose();
        BakedModel model = minecraft.getItemRenderer().getModel(stack, minecraft.level, player, 0);

        float centerX = guiGraphics.guiWidth() / 2.0F + xOffset;
        float centerY = guiGraphics.guiHeight() / 2.0F + yOffset;

        poseStack.pushPose();

        poseStack.translate(centerX, centerY, 150.0F);

        float itemScale = 16.0F * scale;
        poseStack.scale(itemScale, -itemScale, itemScale);

        poseStack.mulPose(Axis.XP.rotationDegrees(rotX));
        poseStack.mulPose(Axis.YP.rotationDegrees(rotY));
        poseStack.mulPose(Axis.ZP.rotationDegrees(rotZ));

        boolean flatLight = !model.usesBlockLight();
        if (flatLight)
            Lighting.setupForFlatItems();

        minecraft.getItemRenderer().render(
                stack,
                ItemDisplayContext.GUI,
                false,
                poseStack,
                guiGraphics.bufferSource(),
                LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                model
        );

        guiGraphics.flush();

        if (flatLight)
            Lighting.setupFor3DItems();

        poseStack.popPose();
    }
}
