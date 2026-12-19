package com.wdiscute.echoes.item.buildingstick;

import com.wdiscute.echoes.registry.ECDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BuildingStickItem extends Item
{
    public BuildingStickItem(Properties properties)
    {
        super(properties.stacksTo(1));
    }

    public static BuildingStickSettings getSettings(ItemStack stack)
    {
        List<Block> empty = Collections.nCopies(BuildingStickSettings.ROWS, Blocks.AIR);
        return stack.getOrDefault(ECDataComponents.BUILDING_STICK.get(), new BuildingStickSettings(BuildingStickSettings.Mode.CUBE, 3, Blocks.AIR, empty, empty));
    }

    public static Block getPlaceBlock(Player player, BuildingStickSettings settings)
    {
        //offhand block first
        Block offhand = Block.byItem(player.getOffhandItem().getItem());
        if (offhand != Blocks.AIR) return offhand;

        return settings.block();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);

        //sneak opens the settings
        if (player.isShiftKeyDown())
        {
            if (!level.isClientSide)
                player.openMenu(new SimpleMenuProvider((id, inv, p) -> new BuildingStickMenu(id, inv), stack.getHoverName()));

            return InteractionResultHolder.success(stack);
        }

        if (!level.isClientSide)
            build(player);

        return InteractionResultHolder.success(stack);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context)
    {
        //goes before the clicked block reacts
        if (context.getPlayer() == null) return InteractionResult.PASS;
        return use(context.getLevel(), context.getPlayer(), context.getHand()).getResult();
    }

    public static void build(Player player)
    {
        if (!player.isCreative()) return;
        if (!(player.getMainHandItem().getItem() instanceof BuildingStickItem)) return;

        //50 block range
        HitResult hit = player.pick(50, 1, false);
        if (hit.getType() != HitResult.Type.BLOCK) return;

        for (Map.Entry<BlockPos, BlockState> entry : getPlacements(player.level(), player, (BlockHitResult) hit, false).entrySet())
            player.level().setBlock(entry.getKey(), entry.getValue(), Block.UPDATE_ALL);
    }

    public static Map<BlockPos, BlockState> getPlacements(Level level, Player player, BlockHitResult hit, boolean preview)
    {
        BuildingStickSettings settings = getSettings(player.getMainHandItem());
        Map<BlockPos, BlockState> placements = new HashMap<>();
        int size = settings.size();
        int min = -(size - 1) / 2;

        //swap, cube around the clicked block
        if (settings.mode() == BuildingStickSettings.Mode.SWAP)
        {
            BlockPos center = hit.getBlockPos();
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(min, min, min), center.offset(min + size - 1, min + size - 1, min + size - 1)))
            {
                BlockState state = level.getBlockState(pos);
                if (state.isAir()) continue;

                for (int i = 0; i < settings.from().size(); i++)
                    if (settings.from().get(i) == state.getBlock())
                        placements.put(pos.immutable(), settings.to().get(i).withPropertiesOf(state));
            }

            return placements;
        }

        BlockState state = getPlaceBlock(player, settings).defaultBlockState();
        if (state.isAir()) return placements;

        //grows out of the clicked face, first and second are the face's own axes
        Direction normal = hit.getDirection();
        Direction first = Direction.UP;
        Direction second = Direction.SOUTH;
        if (normal.getAxis() == Direction.Axis.Y)
            first = Direction.EAST;
        if (normal.getAxis() == Direction.Axis.Z)
            second = Direction.EAST;

        BlockPos start = hit.getBlockPos().relative(normal);

        //cube, centered on the block in front of the clicked face
        if (settings.mode() == BuildingStickSettings.Mode.CUBE)
        {
            for (int a = min; a < min + size; a++)
                for (int b = min; b < min + size; b++)
                    for (int c = min; c < min + size; c++)
                        place(level, placements, start.offset(a, b, c), state);
        }

        //square
        else if (settings.mode() == BuildingStickSettings.Mode.SQUARE)
        {
            for (int a = min; a < min + size; a++)
                for (int b = min; b < min + size; b++)
                    place(level, placements, start.relative(first, a).relative(second, b), state);
        }

        //circle, size is the radius
        else if (settings.mode() == BuildingStickSettings.Mode.CIRCLE)
        {
            for (int a = -size + 1; a < size; a++)
                for (int b = -size + 1; b < size; b++)
                    if (a * a + b * b <= (size - 0.5) * (size - 0.5))
                        place(level, placements, start.relative(first, a).relative(second, b), state);
        }

        //sphere, size is the radius, centered on the block in front of the clicked face
        else if (settings.mode() == BuildingStickSettings.Mode.SPHERE)
        {
            for (int a = -size + 1; a < size; a++)
                for (int b = -size + 1; b < size; b++)
                    for (int c = -size + 1; c < size; c++)
                        if (a * a + b * b + c * c <= (size - 0.5) * (size - 0.5))
                            place(level, placements, start.offset(a, b, c), state);
        }

        //pillar
        else if (settings.mode() == BuildingStickSettings.Mode.PILLAR)
        {
            for (int c = 0; c < size; c++)
                place(level, placements, start.relative(normal, c), state);
        }

        //random pillar, full height in the preview
        else if (settings.mode() == BuildingStickSettings.Mode.RANDOM_PILLAR)
        {
            int height = size;
            if (!preview)
                height = player.getRandom().nextInt(size) + 1;

            for (int c = 0; c < height; c++)
                place(level, placements, start.relative(normal, c), state);
        }

        return placements;
    }

    private static void place(Level level, Map<BlockPos, BlockState> placements, BlockPos pos, BlockState state)
    {
        if (level.getBlockState(pos).canBeReplaced())
            placements.put(pos, state);
    }
}
