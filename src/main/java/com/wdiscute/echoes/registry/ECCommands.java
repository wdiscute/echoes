package com.wdiscute.echoes.registry;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.builder.BuilderSession;
import com.wdiscute.echoes.entity.misc.portal.TimelessPortalEntity;
import com.wdiscute.echoes.item.BlueprintItem;
import com.wdiscute.echoes.souls.SoulsAPI;
import com.wdiscute.echoes.upgrades.BlacksmithEntry;
import com.wdiscute.echoes.timeless.TimelessData;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.TimelessLevelEntry;
import com.wdiscute.echoes.timeless.type.DefaultTimelessType;
import com.wdiscute.echoes.timeless.type.TimedTimelessType;
import com.wdiscute.echoes.timeless.TimelessManager;
import com.wdiscute.echoes.wisps.WispAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StructureBlock;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.properties.StructureMode;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public interface ECCommands
{
    DynamicCommandExceptionType ERROR_NO_INSTANCE = new DynamicCommandExceptionType(
            o -> Component.literal("No Timeless Instance found close-by")
    );

    static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context)
    {
        dispatcher.register(Commands.literal("timeless")
                .requires(sourceStack -> sourceStack.hasPermission(2))

                //timeless instance
                .then(Commands.literal("instance")

                        //timeless instance playtest
                        .then(Commands.literal("playtest")
                                .then(Commands.argument("level_id", ResourceLocationArgument.id())
                                        .suggests((c, builder) -> SharedSuggestionProvider.suggestResource(
                                                ECDataEntries.TIMELESS_LEVELS.get().stream().map(TimelessLevelEntry::id),
                                                builder))
                                        .executes(c ->
                                                playtest(
                                                        c.getSource().getPlayerOrException(),
                                                        ResourceLocationArgument.getId(c, "level_id")
                                                )
                                        )
                                )
                        )

                        //timeless instance reset_progress
                        .then(Commands.literal("reset_progress")
                                .executes(c ->
                                        resetProgress(
                                                c.getSource().getPlayerOrException()
                                        )
                                )
                        )

                        //timeless instance spawn_anomaly
                        .then(Commands.literal("spawn_anomaly")
                                .then(Commands.argument("anomaly_id", ResourceLocationArgument.id())
                                        .suggests((c, builder) -> SharedSuggestionProvider.suggestResource(
                                                ECDataEntries.TIMELESS_LEVELS.get().stream().filter(o -> o.type().isAnomaly()).map(TimelessLevelEntry::id),
                                                builder))
                                        .executes(c ->
                                                spawnAnomaly(
                                                        c.getSource().getPlayerOrException(),
                                                        ResourceLocationArgument.getId(c, "anomaly_id")
                                                )
                                        )
                                )
                        )

                        //timeless instance debug
                        .then(Commands.literal("debug")
                                .executes(c ->
                                        debugInstances(
                                                c.getSource()
                                        )
                                )
                        )
                )

                //timeless structure
                .then(Commands.literal("structure")

                        //timeless structure save
                        .then(Commands.literal("save")
                                .then(Commands.argument("size", IntegerArgumentType.integer(1, 256))
                                        .executes(c ->
                                                saveStructures(
                                                        c.getSource().getPlayerOrException(),
                                                        IntegerArgumentType.getInteger(c, "size")
                                                )
                                        )
                                )
                        )

                        //timeless structure setup
                        .then(Commands.literal("setup")
                                .then(Commands.argument("folder", StringArgumentType.word())
                                        .then(Commands.argument("x", IntegerArgumentType.integer(1, 9))
                                                .then(Commands.argument("y", IntegerArgumentType.integer(1, 9))
                                                        .then(Commands.argument("z", IntegerArgumentType.integer(1, 26))
                                                                .executes(c ->
                                                                        setupStructures(
                                                                                c.getSource().getPlayerOrException(),
                                                                                StringArgumentType.getString(c, "folder"),
                                                                                IntegerArgumentType.getInteger(c, "x"),
                                                                                IntegerArgumentType.getInteger(c, "y"),
                                                                                IntegerArgumentType.getInteger(c, "z")
                                                                        )
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                )

                //timeless build
                .then(Commands.literal("build")
                        .executes(c ->
                                build(
                                        c.getSource().getPlayerOrException()
                                )
                        )
                )

                //timeless swap_inventory
                .then(Commands.literal("swap_inventory")
                        .executes(c ->
                                swap(
                                        c.getSource().getPlayerOrException()
                                )
                        )
                )

                //timeless make_item_timeless
                .then(Commands.literal("make_item_timeless")
                        .executes(c ->
                                makeItemTimeless(
                                        c.getSource().getPlayerOrException()
                                )
                        )
                )

                //timeless blueprint
                .then(Commands.literal("blueprint")
                        .then(Commands.literal("award_all")
                                .executes(c -> awardAllBlueprints(c.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(c -> awardAllBlueprints(EntityArgument.getPlayer(c, "player")))
                                )
                        )
                        .then(Commands.argument("entry", ResourceLocationArgument.id())
                                .suggests((c, builder) -> SharedSuggestionProvider.suggestResource(
                                        c.getSource().registryAccess().registryOrThrow(Echoes.BLACKSMITH_ENTRY_KEY).keySet(),
                                        builder))
                                .executes(c ->
                                        giveBlueprint(
                                                c.getSource().getPlayerOrException(),
                                                ResourceLocationArgument.getId(c, "entry")
                                        )
                                )
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(c ->
                                                giveBlueprint(
                                                        EntityArgument.getPlayer(c, "player"),
                                                        ResourceLocationArgument.getId(c, "entry")
                                                )
                                        )
                                )
                        )
                )

                //timeless souls
                .then(Commands.literal("souls")
                        .then(Commands.literal("add")
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                        .executes(c ->
                                                addSouls(
                                                        c.getSource().getPlayerOrException(),
                                                        FloatArgumentType.getFloat(c, "amount")
                                                )
                                        )
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(c ->
                                                        addSouls(
                                                                EntityArgument.getPlayer(c, "player"),
                                                                FloatArgumentType.getFloat(c, "amount")
                                                        )
                                                )
                                        )
                                )
                        )
                        .then(Commands.literal("set")
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                        .executes(c ->
                                                setSouls(
                                                        c.getSource().getPlayerOrException(),
                                                        FloatArgumentType.getFloat(c, "amount")
                                                )
                                        )
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(c ->
                                                        setSouls(
                                                                EntityArgument.getPlayer(c, "player"),
                                                                FloatArgumentType.getFloat(c, "amount")
                                                        )
                                                )
                                        )
                                )
                        )
                        .then(Commands.literal("remove")
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                        .executes(c ->
                                                removeSouls(
                                                        c.getSource().getPlayerOrException(),
                                                        FloatArgumentType.getFloat(c, "amount")
                                                )
                                        )
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(c ->
                                                        removeSouls(
                                                                EntityArgument.getPlayer(c, "player"),
                                                                FloatArgumentType.getFloat(c, "amount")
                                                        )
                                                )
                                        )
                                )
                        )
                        .then(Commands.literal("max")
                                .then(Commands.literal("add")
                                        .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                                .executes(c ->
                                                        setMaxSouls(
                                                                c.getSource().getPlayerOrException(),
                                                                SoulsAPI.getMaxSouls(c.getSource().getPlayerOrException()) + FloatArgumentType.getFloat(c, "amount")
                                                        )
                                                )
                                                .then(Commands.argument("player", EntityArgument.player())
                                                        .executes(c ->
                                                                setMaxSouls(
                                                                        EntityArgument.getPlayer(c, "player"),
                                                                        SoulsAPI.getMaxSouls(EntityArgument.getPlayer(c, "player")) + FloatArgumentType.getFloat(c, "amount")
                                                                )
                                                        )
                                                )
                                        )
                                )
                                .then(Commands.literal("set")
                                        .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                                .executes(c ->
                                                        setMaxSouls(
                                                                c.getSource().getPlayerOrException(),
                                                                FloatArgumentType.getFloat(c, "amount")
                                                        )
                                                )
                                                .then(Commands.argument("player", EntityArgument.player())
                                                        .executes(c ->
                                                                setMaxSouls(
                                                                        EntityArgument.getPlayer(c, "player"),
                                                                        FloatArgumentType.getFloat(c, "amount")
                                                                )
                                                        )
                                                )
                                        )
                                )
                                .then(Commands.literal("remove")
                                        .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                                .executes(c ->
                                                        setMaxSouls(
                                                                c.getSource().getPlayerOrException(),
                                                                SoulsAPI.getMaxSouls(c.getSource().getPlayerOrException()) - FloatArgumentType.getFloat(c, "amount")
                                                        )
                                                )
                                                .then(Commands.argument("player", EntityArgument.player())
                                                        .executes(c ->
                                                                setMaxSouls(
                                                                        EntityArgument.getPlayer(c, "player"),
                                                                        SoulsAPI.getMaxSouls(EntityArgument.getPlayer(c, "player")) - FloatArgumentType.getFloat(c, "amount")
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                )

                //timeless wisps
                .then(Commands.literal("wisps")
                        .then(Commands.literal("list")
                                .executes(c -> listWisps(c.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(c -> listWisps(EntityArgument.getPlayer(c, "player")))
                                )
                        )
                        .then(Commands.literal("add")
                                .then(Commands.argument("wisp", ResourceLocationArgument.id())
                                        .executes(c -> addWisp(c.getSource().getPlayerOrException(), ResourceLocationArgument.getId(c, "wisp")))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(c -> addWisp(EntityArgument.getPlayer(c, "player"), ResourceLocationArgument.getId(c, "wisp")))
                                        )
                                )
                        )
                        .then(Commands.literal("remove")
                                .then(Commands.argument("wisp", ResourceLocationArgument.id())
                                        .suggests((c, builder) -> SharedSuggestionProvider.suggestResource(
                                                WispAPI.getWisps(c.getSource().getPlayerOrException()),
                                                builder))
                                        .executes(c -> removeWisp(c.getSource().getPlayerOrException(), ResourceLocationArgument.getId(c, "wisp")))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(c -> removeWisp(EntityArgument.getPlayer(c, "player"), ResourceLocationArgument.getId(c, "wisp")))
                                        )
                                )
                        )
                        .then(Commands.literal("reset")
                                .executes(c -> resetWisps(c.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(c -> resetWisps(EntityArgument.getPlayer(c, "player")))
                                )
                        )
                )
        );
    }

    private static int saveStructures(ServerPlayer player, int size) throws CommandSyntaxException
    {
        ServerLevel sl = player.serverLevel();
        BlockPos center = player.blockPosition();
        List<String> saved = new ArrayList<>();
        List<String> failed = new ArrayList<>();

        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-size, -size, -size), center.offset(size, size, size)))
        {
            if (!(sl.getBlockEntity(pos) instanceof StructureBlockEntity sbe)) continue;

            if (sbe.getMode() != StructureMode.SAVE) continue;

            if (sbe.saveStructure())
                saved.add(sbe.getStructureName());
            else
                failed.add(sbe.getStructureName() + " at " + pos.toShortString());
        }

        //saved
        player.sendSystemMessage(Component.literal("Saved " + saved.size() + " structures:"));
        for (String name : saved)
            player.sendSystemMessage(Component.literal(" - " + name));

        //failed
        if (!failed.isEmpty())
        {
            player.sendSystemMessage(Component.literal(failed.size() + " failed:"));
            for (String name : failed)
                player.sendSystemMessage(Component.literal(" - " + name));
        }

        return saved.size();
    }

    private static int setupStructures(ServerPlayer player, String folder, int sizeX, int sizeY, int sizeZ)
    {
        ServerLevel sl = player.serverLevel();
        BlockPos origin = new BlockPos(player.getBlockX(), -61, player.getBlockZ());

        for (int z = 0; z < sizeZ; z++)
        {
            String letter = String.valueOf((char) ('a' + z));

            for (int x = 0; x < sizeX; x++)
            {
                for (int y = 0; y < sizeY; y++)
                {
                    BlockPos pos = origin.offset(x * 48, y * 48, z * 48);
                    sl.setBlockAndUpdate(pos, Blocks.STRUCTURE_BLOCK.defaultBlockState().setValue(StructureBlock.MODE, StructureMode.SAVE));

                    if (!(sl.getBlockEntity(pos) instanceof StructureBlockEntity sbe)) continue;

                    //echoes:timeless/folder/prisma_a11
                    sbe.setStructureName("echoes:timeless/" + folder + "/prisma_" + letter + (x + 1) + (y + 1));
                    sbe.setStructureSize(new Vec3i(48, 48, 48));
                    sbe.setShowBoundingBox(true);
                    sbe.setChanged();
                    sl.sendBlockUpdated(pos, sbe.getBlockState(), sbe.getBlockState(), 3);
                }
            }
        }

        player.sendSystemMessage(Component.literal("Placed " + sizeX * sizeY * sizeZ + " structure blocks at " + origin.toShortString()));
        return sizeX * sizeY * sizeZ;
    }

    private static int playtest(ServerPlayer player, ResourceLocation id) throws CommandSyntaxException
    {
        //the builder has its own playtest
        if (player.level().dimension().equals(Echoes.BUILDER))
            throw new SimpleCommandExceptionType(Component.translatable("echoes.level_builder.leave_first")).create();

        TimelessInstance instance = TimelessManager.getOrCreate(player.level().getServer(), UUID.randomUUID());

        instance.setLevel(new TimelessLevelEntry(id, 0, List.of(), new DefaultTimelessType()));

        instance.addPlayer(player);

        return 1;
    }

    private static int giveBlueprint(ServerPlayer player, ResourceLocation id) throws CommandSyntaxException
    {
        BlacksmithEntry entry = player.registryAccess().registryOrThrow(Echoes.BLACKSMITH_ENTRY_KEY).get(id);
        if (entry == null)
            throw new SimpleCommandExceptionType(Component.literal(id + " is not a blacksmith entry")).create();

        player.getInventory().placeItemBackInInventory(BlueprintItem.create(id, entry));
        return 1;
    }

    //unlocks every blacksmith entry without giving any blueprint items
    private static int awardAllBlueprints(ServerPlayer player)
    {
        List<ResourceLocation> all = new ArrayList<>(player.registryAccess().registryOrThrow(Echoes.BLACKSMITH_ENTRY_KEY).keySet());
        player.setData(ECDataAttachments.UNLOCKED_BLUEPRINTS, all);
        player.sendSystemMessage(Component.translatable("echoes.blueprint.learned_all"));
        return all.size();
    }

    private static int spawnAnomaly(ServerPlayer player, ResourceLocation id) throws CommandSyntaxException
    {
        ServerLevel sl = player.serverLevel();

        if (!sl.dimension().equals(Echoes.TIMELESS) || TimelessManager.getClosest(sl.getServer(), player.blockPosition(), 1000) == null)
            throw ERROR_NO_INSTANCE.create(null);

        TimelessLevelEntry entry = TimelessLevelEntry.get(id);
        if (entry == null || !entry.type().isAnomaly())
            throw new SimpleCommandExceptionType(Component.literal(id + " is not an anomaly")).create();

        //portal 3 blocks in front of the player
        Direction facing = player.getDirection();
        TimelessPortalEntity portal = TimelessPortalEntity.spawn(sl, player.blockPosition().relative(facing, 3).below(), facing.toYRot());
        portal.anomaly = id;
        return 1;
    }

    private static int debugInstances(CommandSourceStack source)
    {
        TimelessManager manager = TimelessManager.getSavedData(source.getServer());
        ServerLevel sl = source.getServer().getLevel(Echoes.TIMELESS);

        source.sendSystemMessage(Component.literal(manager.instances.size() + " instances, next slot " + manager.nextSlot));

        for (TimelessInstance instance : manager.instances)
        {
            //timer
            String time = "none";
            if (instance.type instanceof TimedTimelessType timed)
                time = timed.getTimeToExit() / 20 + "s";

            source.sendSystemMessage(Component.literal(" - " + instance.uuid.toString().substring(0, 8)
                                                       + " " + instance.timelessLevel.id()
                                                       + " [" + instance.type.getRegistryHolderOrThrow().getId() + "]"));
            source.sendSystemMessage(Component.literal("   phase " + instance.phase
                                                       + ", origin " + instance.origin.toShortString()
                                                       + ", players " + instance.getPlayers(sl).size()
                                                       + ", timer " + time
                                                       + ", grace " + instance.grace));
            source.sendSystemMessage(Component.literal("   sculk " + instance.aura.storedStates.size()
                                                       + ", flipped " + instance.aura.flipped.size()
                                                       + ", hub " + instance.type.hubInstance.toString().substring(0, 8)));
        }

        return manager.instances.size();
    }

    private static int addSouls(ServerPlayer player, float amount)
    {
        SoulsAPI.receiveSouls(player, amount);
        player.sendSystemMessage(Component.literal("Souls set to " + SoulsAPI.getSouls(player) + "/" + SoulsAPI.getMaxSouls(player)));
        return 1;
    }

    private static int removeSouls(ServerPlayer player, float amount) throws CommandSyntaxException
    {
        if (!SoulsAPI.consumeSouls(player, amount))
            throw new SimpleCommandExceptionType(Component.literal("Not enough souls")).create();

        player.sendSystemMessage(Component.literal("Souls set to " + SoulsAPI.getSouls(player) + "/" + SoulsAPI.getMaxSouls(player)));
        return 1;
    }

    private static int setSouls(ServerPlayer player, float amount)
    {
        float souls = Math.clamp(amount, 0, SoulsAPI.getMaxSouls(player));
        player.setData(ECDataAttachments.SOULS, souls);
        player.sendSystemMessage(Component.literal("Souls set to " + souls + "/" + SoulsAPI.getMaxSouls(player)));
        return 1;
    }

    private static int setMaxSouls(ServerPlayer player, float amount)
    {
        float max = Math.max(amount, 0);
        player.setData(ECDataAttachments.MAX_SOULS, max);

        //clamp souls to the new max
        player.setData(ECDataAttachments.SOULS, Math.min(SoulsAPI.getSouls(player), max));
        player.sendSystemMessage(Component.literal("Souls set to " + SoulsAPI.getSouls(player) + "/" + max));
        return 1;
    }

    private static int listWisps(ServerPlayer player)
    {
        player.sendSystemMessage(Component.literal("Freed " + WispAPI.getCount(player) + " wisps:"));
        for (ResourceLocation wisp : WispAPI.getWisps(player))
            player.sendSystemMessage(Component.literal(" - " + wisp));
        return WispAPI.getCount(player);
    }

    private static int addWisp(ServerPlayer player, ResourceLocation wisp) throws CommandSyntaxException
    {
        if (!WispAPI.add(player, wisp))
            throw new SimpleCommandExceptionType(Component.literal("Wisp already freed")).create();

        player.sendSystemMessage(Component.literal("Added " + wisp + ", " + WispAPI.getCount(player) + " freed"));
        return 1;
    }

    private static int removeWisp(ServerPlayer player, ResourceLocation wisp) throws CommandSyntaxException
    {
        if (!WispAPI.remove(player, wisp))
            throw new SimpleCommandExceptionType(Component.literal("Wisp not freed yet")).create();

        player.sendSystemMessage(Component.literal("Removed " + wisp + ", " + WispAPI.getCount(player) + " freed"));
        return 1;
    }

    private static int resetWisps(ServerPlayer player)
    {
        WispAPI.reset(player);
        player.sendSystemMessage(Component.literal("Wisps reset"));
        return 1;
    }

    private static int build(ServerPlayer player)
    {
        BuilderSession.open(player);
        return 1;
    }

    private static int swap(ServerPlayer player) throws CommandSyntaxException
    {
        player.getData(ECDataAttachments.TIMELESS_INVENTORY).swap(player);
        return 1;
    }

    private static int makeItemTimeless(ServerPlayer player) throws CommandSyntaxException
    {
        ItemStack mainHandItem = player.getMainHandItem();
        if (!mainHandItem.isEmpty())
        {
            mainHandItem.set(ECDataComponents.TIMELESS, UUID.randomUUID());
        }

        return 1;
    }

    private static int resetProgress(ServerPlayer player) throws CommandSyntaxException
    {
        TimelessData.resetProgress(player);
        return 1;
    }
}
