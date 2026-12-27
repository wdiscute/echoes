package com.wdiscute.echoes.builder.client;

import com.wdiscute.echoes.builder.BuilderMirror;
import com.wdiscute.echoes.network.ECCBBuilderLevelPayload;
import com.wdiscute.echoes.network.ECSBBuilderActionPayload;
import com.wdiscute.echoes.network.ECSBBuilderActionPayload.Action;
import com.wdiscute.echoes.network.ECSBBuilderPairPayload;
import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.utils.ConfigScreen;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class BuilderPairsScreen extends BuilderScreen
{
    public ECCBBuilderLevelPayload payload;
    //prisma block being changed
    @Nullable Block selected = null;
    BuilderFlatButton nothing;
    BuilderFlatButton resetAll;

    public BuilderPairsScreen(ECCBBuilderLevelPayload payload)
    {
        super(Component.translatable("echoes.level_builder.pairs"), 420, 320);
        this.subtitle = title;
        this.payload = payload;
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

        //between the info text and the inventory
        listY += 24;
        listH -= 24 + 82;

        //nothing, while picking a sculk block
        Component text = Component.translatable("echoes.level_builder.pairs.nothing");
        int w = font.width(text) + 12;
        nothing = addRenderableWidget(new BuilderFlatButton(text, false, panelX + panelW - 10 - w, panelY + 35, w, () -> setPair(selected, Blocks.AIR)));

        addTopButton(CommonComponents.GUI_BACK, this::onClose);

        //footer
        resetAll = addFooterButton(Component.translatable("echoes.level_builder.pairs.reset_all"), false, () -> confirm("pairs.reset_all", Action.RESET_PAIRS));
        resetAll.setTooltip(tooltip("pairs.reset_all"));
        addLeftFooterButton(Component.translatable("echoes.level_builder.mirror_nearby"), false, () -> send(Action.MIRROR_NEARBY)).setTooltip(tooltip("mirror_nearby"));
        addLeftFooterButton(Component.translatable("echoes.level_builder.mirror_all"), false, () -> confirm("mirror_all", Action.MIRROR_ALL)).setTooltip(tooltip("mirror_all"));
    }

    private void send(Action action)
    {
        PacketDistributor.sendToServer(new ECSBBuilderActionPayload(action, payload.level().uuid()));
    }

    private void confirm(String key, Action action)
    {
        minecraft.setScreen(new BuilderConfirmScreen(
                this,
                Component.translatable("echoes.level_builder." + key),
                Component.translatable("echoes.level_builder." + key + ".confirm"),
                Component.translatable("echoes.level_builder." + key),
                () -> send(action)));
    }

    private void setPair(Block block, Block sculk)
    {
        PacketDistributor.sendToServer(new ECSBBuilderPairPayload(payload.level().uuid(), block, sculk));
        selected = null;
    }

    private boolean isChanged(Block block)
    {
        return payload.pairs().get(block) != BuilderMirror.getDefaultPairs().get(block);
    }

    private int getColumns()
    {
        return (panelW - 18) / 56;
    }

    //centers the pairs
    private int getPairX(int i)
    {
        return width / 2 - getColumns() * 28 + 2 + i % getColumns() * 56;
    }

    //the delete button sticks out of the corner
    private boolean overPair(int i, int y, double mouseX, double mouseY)
    {
        return ConfigScreen.inside(mouseX, mouseY, getPairX(i), getPairY(i, y) - 2, 54, 22);
    }

    private boolean overDelete(int i, int y, double mouseX, double mouseY)
    {
        return ConfigScreen.inside(mouseX, mouseY, getPairX(i) + 45, getPairY(i, y) - 2, 9, 9);
    }

    private int getPairY(int i, int y)
    {
        return y + 3 + i / getColumns() * 24;
    }

    private int getSlotX(int slot)
    {
        return width / 2 - 81 + slot % 9 * 18;
    }

    private int getSlotY(int slot)
    {
        return panelY + panelH - 106 + slot / 9 * 18;
    }

    private static @Nullable Block getBlock(ItemStack stack)
    {
        if (!(stack.getItem() instanceof BlockItem item)) return null;
        if (item.getBlock() == ECBlocks.TIMELESS_MARKER.get()) return null;
        return item.getBlock();
    }

    @Override
    protected int getListHeight()
    {
        return (payload.pairs().size() + getColumns() - 1) / getColumns() * 24 + 3;
    }

    @Override
    protected void renderList(GuiGraphics guiGraphics, int y, int mouseX, int mouseY)
    {
        List<Block> blocks = new ArrayList<>(payload.pairs().keySet());
        for (int i = 0; i < blocks.size(); i++)
        {
            Block block = blocks.get(i);
            Block sculk = payload.pairs().get(block);
            int x = getPairX(i);
            int rowY = getPairY(i, y);
            boolean hovered = overPair(i, y, mouseX, mouseY);

            //outline while picking a sculk block
            if (block == selected)
                ConfigScreen.rect(guiGraphics, x - 1, rowY - 1, 54, 22, ConfigScreen.TEXT);

            //background, teal when it's not the default
            int color = isChanged(block) ? 0xFF1C3D39 : ConfigScreen.FIELD;
            if (hovered)
                color = FastColor.ARGB32.lerp(0.1f, color, 0xFFFFFFFF);
            ConfigScreen.rect(guiGraphics, x, rowY, 52, 20, color);

            //prisma, arrow, sculk
            ScreenUtils.item(guiGraphics, new ItemStack(block), x + 3, rowY + 2);
            ConfigScreen.icon(guiGraphics, "right", 3, 5, x + 26, rowY + 10, ConfigScreen.TEXT_DIM);
            if (sculk == Blocks.AIR)
                ScreenUtils.centeredText(guiGraphics, font, Component.literal("-"), x + 41, rowY + 6, ConfigScreen.TEXT_DIM, false);
            else
                ScreenUtils.item(guiGraphics, new ItemStack(sculk), x + 33, rowY + 2);

            if (hovered)
            {
                boolean delete = overDelete(i, y, mouseX, mouseY);

                //delete button, above the items
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(0, 0, 200);
                ConfigScreen.rect(guiGraphics, x + 45, rowY - 2, 9, 9, delete ? ConfigScreen.ERROR : 0xFFC03A3A);
                ScreenUtils.fill(guiGraphics, x + 47, rowY + 2, 5, 1, 0xFFFFFFFF);
                guiGraphics.pose().popPose();

                List<Component> tooltip = delete ? getDeleteTooltip() : getPairTooltip(block, sculk);
                setTooltipForNextRenderPass(tooltip.stream().map(Component::getVisualOrderText).toList());
            }
        }
    }

    private static List<Component> getDeleteTooltip()
    {
        return List.of(
                Component.translatable("echoes.level_builder.pairs.delete").withStyle(ChatFormatting.RED),
                Component.translatable("echoes.level_builder.pairs.delete.info").withStyle(ChatFormatting.GRAY));
    }

    private List<Component> getPairTooltip(Block block, Block sculk)
    {
        Block original = BuilderMirror.getDefaultPairs().get(block);
        boolean canReset = original != null && isChanged(block);

        //what it does
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(block.getName());
        tooltip.add(Component.translatable("echoes.level_builder.pairs.turns_into", getSculkName(sculk)).withStyle(ChatFormatting.GRAY));
        if (canReset)
            tooltip.add(Component.translatable("echoes.level_builder.pairs.default", getSculkName(original)).withStyle(ChatFormatting.DARK_GRAY));

        //clicks
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("echoes.level_builder.pairs.change").withStyle(ChatFormatting.YELLOW));
        if (canReset)
            tooltip.add(Component.translatable("echoes.level_builder.pairs.reset").withStyle(ChatFormatting.YELLOW));
        return tooltip;
    }

    private static Component getSculkName(Block sculk)
    {
        if (sculk == Blocks.AIR) return Component.translatable("echoes.level_builder.pairs.nothing");
        return sculk.getName();
    }

    @Override
    protected boolean clickList(int y, double mouseX, double mouseY)
    {
        List<Block> blocks = new ArrayList<>(payload.pairs().keySet());
        for (int i = 0; i < blocks.size(); i++)
        {
            if (overPair(i, y, mouseX, mouseY))
            {
                if (overDelete(i, y, mouseX, mouseY))
                    setPair(blocks.get(i), blocks.get(i));
                else
                    selected = selected == blocks.get(i) ? null : blocks.get(i);
                return true;
            }
        }

        return false;
    }

    @Override
    protected void renderPanel(GuiGraphics guiGraphics, int mouseX, int mouseY)
    {
        nothing.visible = selected != null;
        resetAll.active = !payload.pairs().equals(BuilderMirror.getDefaultPairs());

        //what to do next
        Component info = Component.translatable("echoes.level_builder.pairs.pick_prisma");
        if (selected != null)
            info = Component.translatable("echoes.level_builder.pairs.pick_sculk", selected.getName());
        ScreenUtils.text(guiGraphics, font, info, panelX + 12, panelY + 40, ConfigScreen.TEXT_DIM, false, panelW - 28 - nothing.getWidth());

        //inventory
        for (int slot = 0; slot < 36; slot++)
        {
            ItemStack stack = minecraft.player.getInventory().getItem(slot);
            Block block = getBlock(stack);
            boolean hovered = block != null && ConfigScreen.inside(mouseX, mouseY, getSlotX(slot), getSlotY(slot), 17, 17);
            ScreenUtils.fill(guiGraphics, getSlotX(slot), getSlotY(slot), 17, 17, hovered ? ConfigScreen.FIELD_HOVER : ConfigScreen.FIELD);

            if (block != null)
                ScreenUtils.item(guiGraphics, stack, getSlotX(slot), getSlotY(slot));
            if (hovered)
                setTooltipForNextRenderPass(block.getName());
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button)
    {
        //inventory
        for (int slot = 0; slot < 36; slot++)
        {
            Block block = getBlock(minecraft.player.getInventory().getItem(slot));
            if (block != null && ConfigScreen.inside(mouseX, mouseY, getSlotX(slot), getSlotY(slot), 17, 17))
            {
                ConfigScreen.playClick();
                if (selected == null)
                    selected = block;
                else
                    setPair(selected, block);
                return true;
            }
        }

        //right click resets a pair
        if (button == 1 && ConfigScreen.inside(mouseX, mouseY, panelX, listY, panelW - 8, listH))
        {
            List<Block> blocks = new ArrayList<>(payload.pairs().keySet());
            for (int i = 0; i < blocks.size(); i++)
            {
                Block block = blocks.get(i);
                Block original = BuilderMirror.getDefaultPairs().get(block);
                if (original != null && isChanged(block) && overPair(i, listY - (int) scroll, mouseX, mouseY))
                {
                    ConfigScreen.playClick();
                    setPair(block, original);
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onClose()
    {
        minecraft.setScreen(new BuilderLevelScreen(payload));
    }
}
