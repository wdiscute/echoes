package com.wdiscute.echoes.item;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECItems;
import com.wdiscute.echoes.upgrades.BlacksmithEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public class BlueprintItem extends Item
{
    public BlueprintItem(Properties properties)
    {
        super(properties.stacksTo(16));
    }

    public static ItemStack create(ResourceLocation id, BlacksmithEntry entry)
    {
        ItemStack stack = new ItemStack(ECItems.BLUEPRINT.get());
        stack.set(ECDataComponents.BLUEPRINT.get(), id);
        stack.set(DataComponents.ITEM_NAME, Component.translatable("item.echoes.blueprint.named", entry.getBase().item().toStack().getHoverName()));
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack stack = player.getItemInHand(hand);
        ResourceLocation id = stack.get(ECDataComponents.BLUEPRINT.get());
        if (id == null) return InteractionResultHolder.pass(stack);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        BlacksmithEntry entry = level.registryAccess().registryOrThrow(Echoes.BLACKSMITH_ENTRY_KEY).get(id);
        if (entry == null) return InteractionResultHolder.fail(stack);

        if (BlacksmithEntry.isUnlocked(player, id))
        {
            player.displayClientMessage(Component.translatable("echoes.blueprint.already_known"), true);
            return InteractionResultHolder.fail(stack);
        }

        List<ResourceLocation> unlocked = new ArrayList<>(player.getData(ECDataAttachments.UNLOCKED_BLUEPRINTS));
        unlocked.add(id);
        player.setData(ECDataAttachments.UNLOCKED_BLUEPRINTS, unlocked);

        player.displayClientMessage(Component.translatable("echoes.blueprint.learned", entry.getBase().item().toStack().getHoverName()), true);
        level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);

        stack.consume(1, player);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag)
    {
        tooltipComponents.add(Component.translatable("echoes.blueprint.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
