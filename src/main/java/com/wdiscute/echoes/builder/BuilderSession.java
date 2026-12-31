package com.wdiscute.echoes.builder;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.blocks.marker.TimelessMarkerBlock;
import com.wdiscute.echoes.network.ECCBBuilderLevelPayload;
import com.wdiscute.echoes.network.ECCBBuilderOverlayPayload;
import com.wdiscute.echoes.network.ECCBLevelFilePayload;
import com.wdiscute.echoes.network.ECCBMyLevelsPayload;
import com.wdiscute.echoes.network.ECSBBuilderActionPayload;
import com.wdiscute.echoes.registry.ECBlocks;
import com.wdiscute.echoes.registry.ECDataAttachments;
import com.wdiscute.echoes.registry.ECDataEntries;
import com.wdiscute.echoes.registry.ECItems;
import com.wdiscute.echoes.restrictions.Restriction;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.TimelessInventory;
import com.wdiscute.echoes.timeless.TimelessLevelEntry;
import com.wdiscute.echoes.timeless.TimelessManager;
import com.wdiscute.echoes.timeless.type.AnomalyTimelessType;
import com.wdiscute.echoes.timeless.type.DefaultTimelessType;
import com.wdiscute.echoes.timeless.type.TimelessType;
import com.wdiscute.echoes.upgrades.BlacksmithEntry;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class BuilderSession
{
    //folder of the world the level builder uses in singleplayer
    public static final String WORLD = "Timeless Echoes Levels";

    //servers with the builder are made for building
    public static boolean hasBuilder(MinecraftServer server)
    {
        if (server.isDedicatedServer()) return true;
        return server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString().equals(WORLD);
    }

    //creative, and an operator on servers
    public static boolean canBuild(ServerPlayer player)
    {
        if (!hasBuilder(player.getServer())) return false;
        if (!player.isCreative()) return false;
        if (player.level().dimension().equals(Echoes.TIMELESS)) return false;
        if (player.getServer().isSingleplayerOwner(player.getGameProfile())) return true;
        return player.hasPermissions(2);
    }

    //ends a playtest left running, tells the player when they can't build
    private static boolean prepare(ServerPlayer player)
    {
        if (player.hasData(ECDataAttachments.PLAYTEST_RETURN))
            endPlaytest(player);

        if (canBuild(player)) return true;

        if (!hasBuilder(player.getServer()))
        {
            player.displayClientMessage(Component.translatable("echoes.level_builder.other_world"), true);
            return false;
        }

        player.displayClientMessage(Component.translatable("echoes.level_builder.not_allowed"), true);
        return false;
    }

    //page of the level the player is in, or every level outside the builder
    public static void open(ServerPlayer player)
    {
        if (!prepare(player)) return;

        BuilderLevel level = getCurrentLevel(player);
        if (level == null)
            openMyLevels(player);
        else
            openLevel(player, level, false);
    }

    private static @Nullable BuilderLevel getCurrentLevel(ServerPlayer player)
    {
        if (!player.level().dimension().equals(Echoes.BUILDER)) return null;

        BuilderLevel level = BuilderManager.get(player.getServer()).getAt(player.blockPosition());
        if (level == null) return null;
        return level.deletedIn.isEmpty() ? level : null;
    }

    private static void openMyLevels(ServerPlayer player)
    {
        StructureTemplateManager structures = player.getServer().getStructureManager();

        //levels that can be copied
        List<TimelessLevelEntry> templates = ECDataEntries.TIMELESS_LEVELS.get()
                .stream()
                .filter(o -> structures.get(o.id().withSuffix("/prisma")).isPresent())
                .toList();

        PacketDistributor.sendToPlayer(player, new ECCBMyLevelsPayload(
                BuilderManager.get(player.getServer()).levels.stream().map(ECCBMyLevelsPayload.Entry::new).toList(),
                templates));
    }

    //the level selector only opens the settings
    private static void openLevel(ServerPlayer player, BuilderLevel level, boolean onlySettings)
    {
        ServerLevel sl = player.getServer().getLevel(Echoes.BUILDER);
        PacketDistributor.sendToPlayer(player, new ECCBBuilderLevelPayload(level, new BuilderReport(sl, level), onlySettings));
    }

    public static void handleAction(ServerPlayer player, ECSBBuilderActionPayload payload)
    {
        if (!prepare(player)) return;

        ServerLevel sl = player.getServer().getLevel(Echoes.BUILDER);
        BuilderManager manager = BuilderManager.get(player.getServer());
        BuilderLevel level = manager.getLevel(payload.level());

        switch (payload.action())
        {
            case OPEN -> open(player);
            case MY_LEVELS -> openMyLevels(player);
            case CREATE -> create(player, sl, payload.name(), payload.template());
            case IMPORT_TEMPLATE -> importTemplate(player, payload.name(), payload.template());
            case PLAYTEST_TEMPLATE -> playtestTemplate(player, payload.template());
            case SWITCH_SIDE -> switchSide(player);
            case MOVE -> manager.move(payload.level(), payload.template());
        }

        //the rest needs a level
        if (level == null) return;

        //deleted levels can only be restored
        if (level.deletedIn.isPresent())
        {
            if (payload.action() == ECSBBuilderActionPayload.Action.RESTORE)
            {
                level.deletedIn = Optional.empty();
                manager.setDirty();
                openMyLevels(player);
            }
            return;
        }

        switch (payload.action())
        {
            case ENTER -> enter(player, level);
            case SETTINGS -> openLevel(player, level, true);
            case COPY ->
            {
                BuilderFiles.placeBuiltIn(sl, level);
                BuilderReport report = new BuilderReport(sl, level);
                BuilderLevel copy = manager.create(cleanName(level.name + " 2"), level.author, level.type);
                copy.pairs.putAll(level.pairs);
                copy.depth = level.depth;
                copy.copyEntry(new TimelessLevelEntry(copy.getId(), level.weight, level.restrictions, level.type));

                if (report.bounds != null)
                {
                    StructureTemplate prisma = new StructureTemplate();
                    StructureTemplate sculk = new StructureTemplate();
                    BuilderFiles.fillTemplate(sl, prisma, report.bounds, false);
                    BuilderFiles.fillTemplate(sl, sculk, report.bounds, true);
                    BuilderFiles.place(sl, copy, prisma, sculk);
                }
                openMyLevels(player);
            }
            case DELETE ->
            {
                //nobody stays in it
                for (ServerPlayer sp : List.copyOf(sl.players()))
                    if (level.isInSlot(sp.blockPosition()))
                        leave(sp);

                level.deletedIn = Optional.of(BuilderLevel.SESSION);
                manager.setDirty();
                openMyLevels(player);
            }
            case RENAME ->
            {
                level.name = cleanName(payload.name());
                manager.setDirty();
            }
            case SET_TYPE ->
            {
                //picking the same one keeps its numbers
                for (TimelessType type : TimelessType.getBuildableTypes())
                    if (type.getId().toString().equals(payload.template()) && !type.getId().equals(level.type.getId()))
                        setType(manager, level, type);

                openLevel(player, level, false);
            }
            case SET_FIELD ->
            {
                TimelessType type = setField(level.type.getBuilderFields(), payload);
                if (type != null)
                    setType(manager, level, type);
            }
            case SET_AUTHOR ->
            {
                level.author = cleanName(payload.template());
                manager.setDirty();
            }
            case SET_WEIGHT ->
            {
                if (!payload.template().matches("[0-9]{1,5}")) return;
                level.weight = Mth.clamp(Integer.parseInt(payload.template()), 0, 10000);
                manager.setDirty();
            }
            case ADD_RESTRICTION ->
            {
                for (Restriction restriction : Restriction.getBuildableRestrictions())
                    if (restriction.getId().toString().equals(payload.template()))
                        level.restrictions.add(restriction);

                manager.setDirty();
                openLevel(player, level, false);
            }
            case REMOVE_RESTRICTION ->
            {
                if (payload.value() < 0) return;
                if (payload.value() >= level.restrictions.size()) return;

                level.restrictions.remove((int) payload.value());
                manager.setDirty();
                openLevel(player, level, false);
            }
            case SET_RESTRICTION_FIELD ->
            {
                if (payload.value() < 0) return;
                if (payload.value() >= level.restrictions.size()) return;

                Restriction restriction = setField(level.restrictions.get((int) payload.value()).getBuilderFields(), payload);
                if (restriction == null) return;

                level.restrictions.set((int) payload.value(), restriction);
                manager.setDirty();
            }
            case SET_DEPTH ->
            {
                level.depth = (int) Mth.clamp(payload.value(), 0, 100);
                manager.setDirty();
            }
            case GO_TO ->
            {
                BlockPos bp = BlockPos.of(payload.value());
                if (player.level() == sl && level.isInSlot(bp))
                    player.teleportTo(sl, bp.getX() + 0.5, bp.getY() + 1, bp.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot());
            }
            case MIRROR_NEARBY ->
            {
                BlockPos bp = player.blockPosition();
                if (!BuilderLevel.isPrismaSide(bp))
                    bp = BuilderLevel.getTwin(bp);

                BuilderMirror.mirrorArea(sl, level, new BoundingBox(bp).inflatedBy(8));
                openLevel(player, level, false);
            }
            case MIRROR_ALL ->
            {
                BuilderMirror.mirrorArea(sl, level, BoundingBox.infinite());
                openLevel(player, level, false);
            }
            case RESET_PAIRS ->
            {
                BuilderMirror.resetPairs(sl, level);
                openLevel(player, level, false);
            }
            case PLAYTEST -> startPlaytest(player, sl, level);
            case EXPORT -> export(player, sl, level);
            case SAVE_TO_MOD -> saveToMod(player, sl, level);
        }
    }

    //new version of what has the field, null if it can't be used
    private static <T> @Nullable T setField(List<BuilderField<T>> fields, ECSBBuilderActionPayload payload)
    {
        for (BuilderField<T> field : fields)
            if (field.translationKey().equals(payload.name())) return field.setter().apply(payload.template());

        return null;
    }

    //has to be beaten again with the new type
    private static void setType(BuilderManager manager, BuilderLevel level, TimelessType type)
    {
        level.type = type;
        level.beaten = false;
        level.changed = true;
        manager.setDirty();
    }

    private static String cleanName(String name)
    {
        String cleaned = name.strip();
        if (cleaned.length() > 40)
            cleaned = cleaned.substring(0, 40);
        return cleaned.isEmpty() ? "Level" : cleaned;
    }

    private static void create(ServerPlayer player, ServerLevel sl, String name, String template)
    {
        BuilderLevel level = null;
        ResourceLocation id = ResourceLocation.tryParse(template);

        //copy of an existing level
        if (id != null && !template.isEmpty())
            level = BuilderFiles.copyTimelessLevel(sl, id, cleanName(name), player.getGameProfile().getName());

        //empty level, spawn point on a small platform
        if (level == null)
        {
            level = BuilderManager.get(sl.getServer()).create(cleanName(name), player.getGameProfile().getName(), new DefaultTimelessType());

            BlockPos center = level.getCenter();
            for (BlockPos bp : BlockPos.betweenClosed(center.offset(-4, -1, -4), center.offset(4, -1, 4)))
                sl.setBlockAndUpdate(bp, ECBlocks.GLEEMSLATE_BRICKS.get().defaultBlockState());
            sl.setBlockAndUpdate(center, ECBlocks.TIMELESS_MARKER.get().defaultBlockState().setValue(TimelessMarkerBlock.TYPE, TimelessMarkerBlock.Type.SPAWN_POINT));
            BuilderMirror.applyChanges(sl);
        }

        enter(player, level);
    }

    //adds a copy of a built-in level, its blocks are placed once it's opened
    private static void importTemplate(ServerPlayer player, String name, String template)
    {
        ResourceLocation id = ResourceLocation.tryParse(template);
        if (id == null) return;

        TimelessLevelEntry entry = TimelessLevelEntry.get(id);
        if (entry == null) return;

        BuilderLevel level = BuilderManager.get(player.getServer()).create(cleanName(name), player.getGameProfile().getName(), BuilderLevel.getBuildableType(entry.type()));
        level.template = Optional.of(id);
        level.copyEntry(entry);
        openMyLevels(player);
    }

    //plays a built-in level without importing it
    private static void playtestTemplate(ServerPlayer player, String template)
    {
        ResourceLocation id = ResourceLocation.tryParse(template);
        if (id == null) return;

        TimelessLevelEntry entry = TimelessLevelEntry.get(id);
        if (entry == null) return;

        play(player, Util.NIL_UUID, id, BuilderLevel.getBuildableType(entry.type()), 1);
    }

    public static void importLevel(ServerPlayer player, byte[] bytes)
    {
        if (!prepare(player)) return;

        BuilderLevel level = BuilderFiles.importLevel(player.getServer().getLevel(Echoes.BUILDER), bytes);
        if (level == null)
            player.sendSystemMessage(Component.translatable("echoes.level_builder.import_failed"));
        else
            enter(player, level);
    }

    public static void setPair(ServerPlayer player, UUID uuid, Block block, Block sculk)
    {
        if (!canBuild(player)) return;

        ServerLevel sl = player.getServer().getLevel(Echoes.BUILDER);
        BuilderLevel level = BuilderManager.get(player.getServer()).getLevel(uuid);
        if (level == null) return;

        BuilderMirror.setPair(sl, level, block, sculk);
        openLevel(player, level, false);
    }

    private static void enter(ServerPlayer player, BuilderLevel level)
    {
        ServerLevel sl = player.getServer().getLevel(Echoes.BUILDER);
        BuilderFiles.placeBuiltIn(sl, level);
        BuilderReport report = new BuilderReport(sl, level);

        //next to the spawn point, or on top of the level
        BlockPos bp = level.getCenter();
        List<BlockPos> spawns = report.markers.getOrDefault(TimelessMarkerBlock.Type.SPAWN_POINT, List.of());
        if (!spawns.isEmpty())
            bp = spawns.getFirst().above();
        else if (report.bounds != null)
            bp = report.bounds.getCenter().atY(report.bounds.maxY() + 1);

        boolean outside = !player.level().dimension().equals(Echoes.BUILDER);
        Vec3 pos = player.position();
        BuilderReturn data = new BuilderReturn(player.level().dimension(), pos, player.getYRot(), player.getXRot(), player.gameMode.getGameModeForPlayer(), new TimelessInventory(Map.of()));

        player.teleportTo(sl, bp.getX() + 0.5, bp.getY(), bp.getZ() + 0.5, Set.of(), 0, 0);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();

        if (!outside) return;
        if (player.level() != sl) return;

        //swap to building items
        player.setData(ECDataAttachments.BUILDER_RETURN, new BuilderReturn(data.dimension(), data.pos(), data.yRot(), data.xRot(), data.gameMode(),
                new TimelessInventory(TimelessInventory.replaceItems(player, Map.of()))));

        player.getInventory().add(new ItemStack(ECItems.BUILDING_STICK.get()));
        player.getInventory().add(new ItemStack(ECBlocks.GLEEMSLATE_BRICKS.get()));
        player.getInventory().add(new ItemStack(ECBlocks.GLEEMSLATE_GRASS.get()));
        player.getInventory().add(TimelessMarkerBlock.makeStack(TimelessMarkerBlock.Type.HEART));
        player.getInventory().add(TimelessMarkerBlock.makeStack(TimelessMarkerBlock.Type.GROUND_MELEE_ENEMY));
        player.getInventory().add(TimelessMarkerBlock.makeStack(TimelessMarkerBlock.Type.LANTERN));
        player.getInventory().add(TimelessMarkerBlock.makeStack(TimelessMarkerBlock.Type.CHEST));

        player.sendSystemMessage(Component.translatable("echoes.level_builder.entered", level.name,
                Component.keybind("key.echoes.builder_menu"), Component.keybind("key.echoes.builder_switch_side")));
    }

    private static void leave(ServerPlayer player)
    {
        if (!player.level().dimension().equals(Echoes.BUILDER)) return;

        boolean saved = player.hasData(ECDataAttachments.BUILDER_RETURN);
        BuilderReturn data = saved ? player.getData(ECDataAttachments.BUILDER_RETURN) : BuilderReturn.EMPTY;
        ServerLevel level = player.getServer().getLevel(data.dimension());
        Vec3 pos = data.pos();

        //nowhere to go back to
        if (!saved || level == null)
        {
            level = player.getServer().overworld();
            pos = level.getSharedSpawnPos().getBottomCenter();
        }

        player.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), data.yRot(), data.xRot());
    }

    private static void switchSide(ServerPlayer player)
    {
        if (!player.level().dimension().equals(Echoes.BUILDER)) return;

        int offset = BuilderLevel.isPrismaSide(player.blockPosition()) ? BuilderLevel.SIDE_OFFSET : -BuilderLevel.SIDE_OFFSET;

        //relative, keeps the player's speed
        player.teleportTo(player.serverLevel(), player.getX() + offset, player.getY(), player.getZ(), RelativeMovement.ALL, player.getYRot(), player.getXRot());
    }

    //both sides stay loaded around every player, up to 12 chunks away
    public static void keepSidesLoaded(ServerLevel sl)
    {
        int distance = Math.min(12, sl.getServer().getPlayerList().getViewDistance());
        sl.getChunkSource().setViewDistance(distance);

        for (ServerPlayer sp : sl.players())
        {
            for (BlockPos bp : List.of(sp.blockPosition(), BuilderLevel.getTwin(sp.blockPosition())))
            {
                ChunkPos chunk = new ChunkPos(bp);
                sl.getChunkSource().addRegionTicket(TicketType.PORTAL, chunk, distance + 2, chunk.getMiddleBlockPosition(0));
            }
        }
    }

    //level info on the screen, twice a second
    public static void sendOverlay(ServerLevel sl)
    {
        if (sl.getGameTime() % 10 != 0) return;

        for (ServerPlayer sp : sl.players())
        {
            BuilderLevel level = getCurrentLevel(sp);
            if (level != null)
                PacketDistributor.sendToPlayer(sp, new ECCBBuilderOverlayPayload(level.name, level.type, level.enemies, level.chests));
        }
    }

    private static void startPlaytest(ServerPlayer player, ServerLevel sl, BuilderLevel level)
    {
        if (player.level() != sl) return;

        BuilderReport report = new BuilderReport(sl, level);
        if (report.hasErrors())
        {
            openLevel(player, level, false);
            return;
        }

        //same structures an exported level has, kept in memory until they're placed
        StructureTemplateManager structures = sl.getStructureManager();
        ResourceLocation id = Echoes.rl("builder/" + level.getSlug());
        BuilderFiles.fillTemplate(sl, structures.getOrCreate(id.withSuffix("/prisma")), report.bounds, false);
        BuilderFiles.fillTemplate(sl, structures.getOrCreate(id.withSuffix("/sculk")), report.bounds, true);

        level.changed = false;
        BuilderManager.get(sl.getServer()).setDirty();

        play(player, level.uuid, id, level.type, level.depth);

        structures.remove(id.withSuffix("/prisma"));
        structures.remove(id.withSuffix("/sculk"));
    }

    private static void play(ServerPlayer player, UUID level, ResourceLocation id, TimelessType type, int depth)
    {
        TimelessInstance instance = TimelessManager.getOrCreate(player.getServer(), UUID.randomUUID());
        instance.builderLevel = level;
        instance.setLevel(new TimelessLevelEntry(id, 0, List.of(), type));
        if (instance.type instanceof DefaultTimelessType defaultType)
            defaultType.depth = depth;
        if (instance.type instanceof AnomalyTimelessType anomalyType)
            anomalyType.playtestDepth = depth;

        PlaytestReturn.store(player);
        player.setGameMode(GameType.SURVIVAL);
        giveLoadout(player, depth);
        instance.addPlayer(player);

        player.sendSystemMessage(Component.translatable("echoes.level_builder.playtest_started"));
    }

    //starter weapon, one rarity higher every 3 levels
    private static void giveLoadout(ServerPlayer player, int depth)
    {
        ResourceLocation id = ECDataEntries.STARTER_ITEM.get();
        BlacksmithEntry entry = player.registryAccess().registryOrThrow(Echoes.BLACKSMITH_ENTRY_KEY).get(id);
        if (entry == null) return;

        BlacksmithEntry.Tier best = entry.getBase();
        for (BlacksmithEntry.Tier tier : entry.tiers())
            if (tier.rarity().ordinal() <= depth / 3 && tier.rarity().ordinal() > best.rarity().ordinal())
                best = tier;

        player.getInventory().add(BlacksmithEntry.makeStack(best, id));
    }

    //back to where the playtest started, items and progress are restored on arrival
    public static void endPlaytest(ServerPlayer player)
    {
        PlaytestReturn data = player.getData(ECDataAttachments.PLAYTEST_RETURN);
        TimelessInstance.resetFloating(player);
        player.teleportTo(player.getServer().getLevel(data.dimension()), data.pos().x, data.pos().y, data.pos().z, Set.of(), data.yRot(), data.xRot());
        player.getAbilities().flying = true;
        player.onUpdateAbilities();

        //started outside the builder, back to the level selector
        if (!data.dimension().equals(Echoes.BUILDER))
            openMyLevels(player);
    }

    private static void export(ServerPlayer player, ServerLevel sl, BuilderLevel level)
    {
        BuilderReport report = new BuilderReport(sl, level);
        if (report.hasErrors() || !level.beaten)
        {
            openLevel(player, level, false);
            return;
        }

        try
        {
            PacketDistributor.sendToPlayer(player, new ECCBLevelFilePayload(level.getSlug(), BuilderFiles.export(sl, level, report.bounds)));
        }
        catch (IOException e)
        {
            Echoes.LOGGER.error("Could not export level {}", level.name, e);
            player.sendSystemMessage(Component.translatable("echoes.level_builder.export_failed"));
        }
    }

    //development only, doesn't need to be beaten
    private static void saveToMod(ServerPlayer player, ServerLevel sl, BuilderLevel level)
    {
        if (!BuilderFiles.canSaveToMod()) return;

        BuilderReport report = new BuilderReport(sl, level);
        if (report.bounds == null) return;

        try
        {
            BuilderFiles.saveToMod(sl, level, report.bounds);
            player.sendSystemMessage(Component.translatable("echoes.level_builder.saved_to_mod", level.getId().getPath()));

            //new level
            if (TimelessLevelEntry.get(level.getId()) == null)
                player.sendSystemMessage(Component.translatable("echoes.level_builder.saved_to_mod.new"));
        }
        catch (IOException e)
        {
            Echoes.LOGGER.error("Could not save level {} to the mod", level.name, e);
            player.sendSystemMessage(Component.translatable("echoes.level_builder.export_failed"));
        }
    }

    public static void onChangedDimension(ServerPlayer player)
    {
        //playtest over
        if (!player.level().dimension().equals(Echoes.TIMELESS))
            PlaytestReturn.restore(player);

        //out of the builder
        if (!player.level().dimension().equals(Echoes.BUILDER) && !player.hasData(ECDataAttachments.PLAYTEST_RETURN))
            BuilderReturn.restore(player);
    }
}
