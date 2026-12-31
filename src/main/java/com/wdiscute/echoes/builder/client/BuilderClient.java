package com.wdiscute.echoes.builder.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.wdiscute.echoes.ECConfig;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.builder.BuilderLevel;
import com.wdiscute.echoes.builder.BuilderManager;
import com.wdiscute.echoes.builder.BuilderSession;
import com.wdiscute.echoes.network.ECCBBuilderLevelPayload;
import com.wdiscute.echoes.network.ECCBLevelFilePayload;
import com.wdiscute.echoes.network.ECCBMyLevelsPayload;
import com.wdiscute.echoes.network.ECSBBuilderActionPayload;
import com.wdiscute.echoes.registry.ECKeyMappings;
import com.wdiscute.echoes.timeless.TimelessLevelEntry;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.LongStream;
import java.util.stream.Stream;

public class BuilderClient
{
    //sent once the world loads
    public static CustomPacketPayload pending = null;

    //exported levels
    public static Path getFolder()
    {
        return FMLPaths.GAMEDIR.get().resolve("echoes_levels");
    }

    public static void openFolder()
    {
        try
        {
            Files.createDirectories(getFolder());
            Util.getPlatform().openPath(getFolder());
        }
        catch (IOException e)
        {
            Echoes.LOGGER.error("Could not open the levels folder", e);
        }
    }

    public static List<Path> getFiles()
    {
        if (!Files.isDirectory(getFolder())) return List.of();

        try (Stream<Path> files = Files.list(getFolder()))
        {
            return files.filter(o -> o.toString().endsWith(".zip")).sorted().toList();
        }
        catch (IOException e)
        {
            Echoes.LOGGER.error("Could not read the levels folder", e);
            return List.of();
        }
    }

    public static void saveFile(ECCBLevelFilePayload payload)
    {
        Minecraft mc = Minecraft.getInstance();

        //letters and numbers only
        Path path = getFolder().resolve(payload.name().replaceAll("[^a-z0-9_]", "") + ".zip");

        try
        {
            Files.createDirectories(getFolder());
            Files.write(path, payload.bytes());
            mc.setScreen(new BuilderExportedScreen(path.getFileName().toString()));
        }
        catch (IOException e)
        {
            Echoes.LOGGER.error("Could not save level file", e);
            mc.player.sendSystemMessage(Component.translatable("echoes.level_builder.export_failed"));
        }
    }

    public static void openMyLevels(ECCBMyLevelsPayload payload)
    {
        showLevels(new MyLevelsScreen(payload));
    }

    //keeps the scroll when the list only refreshed
    private static void showLevels(MyLevelsScreen screen)
    {
        if (Minecraft.getInstance().screen instanceof MyLevelsScreen old)
        {
            screen.scroll = old.scroll;
            screen.scrollTarget = old.scrollTarget;
        }

        Minecraft.getInstance().setScreen(screen);
    }

    public static void openLevel(ECCBBuilderLevelPayload payload)
    {
        Minecraft mc = Minecraft.getInstance();

        //stay on the block pairs and settings
        if (mc.screen instanceof BuilderPairsScreen screen)
            screen.payload = payload;
        else if (mc.screen instanceof BuilderSettingsScreen screen)
            screen.setPayload(payload);
        else if (payload.onlySettings())
            mc.setScreen(new BuilderSettingsScreen(payload));
        else
            mc.setScreen(new BuilderLevelScreen(payload));
    }

    public static boolean isInBuilder()
    {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.dimension().equals(Echoes.BUILDER);
    }

    //in the level builder world, or on a server
    private static boolean hasBuilder()
    {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        return server == null || BuilderSession.hasBuilder(server);
    }

    //if the escape menu should have the button
    public static boolean canOpen()
    {
        if (!ECConfig.SHOW_BUILDER_BUTTON.get()) return false;
        return !hasBuilder() || canBuild();
    }

    //if the server would let the player build
    public static boolean canBuild()
    {
        Player player = Minecraft.getInstance().player;
        if (player == null) return false;
        if (!player.isCreative()) return false;
        return player.hasPermissions(2) || Minecraft.getInstance().hasSingleplayerServer();
    }

    //levels of the level builder world
    private static Path getLevelsFile()
    {
        Path world = Minecraft.getInstance().getLevelSource().getLevelPath(BuilderSession.WORLD);
        return DimensionType.getStorageFolder(Echoes.BUILDER, world).resolve("data/level_builder.dat");
    }

    private static boolean hasLevels()
    {
        return Files.exists(getLevelsFile());
    }

    //level builder of the server or the level builder world, other worlds are closed first
    public static void open()
    {
        Minecraft mc = Minecraft.getInstance();

        if (mc.player != null && hasBuilder())
        {
            mc.setScreen(null);
            PacketDistributor.sendToServer(new ECSBBuilderActionPayload(ECSBBuilderActionPayload.Action.OPEN));
            return;
        }

        if (mc.player != null)
        {
            mc.setScreen(new BuilderConfirmScreen(
                    mc.screen,
                    Component.translatable("echoes.level_builder.open_builder"),
                    Component.translatable("echoes.level_builder.close_world"),
                    Component.translatable("echoes.level_builder.open"),
                    BuilderClient::closeWorld));
            return;
        }

        List<ECCBMyLevelsPayload.Entry> levels = List.of();
        if (hasLevels())
        {
            try
            {
                CompoundTag tag = NbtIo.readCompressed(getLevelsFile(), NbtAccounter.unlimitedHeap());
                levels = BuilderManager.load(tag.getCompound("data"), RegistryAccess.EMPTY).levels.stream().map(ECCBMyLevelsPayload.Entry::new).toList();
            }
            catch (IOException e)
            {
                Echoes.LOGGER.error("Could not read the builder levels", e);
            }
        }

        showLevels(new MyLevelsScreen(new ECCBMyLevelsPayload(levels, getShippedLevels())));
    }

    //saves and quits the world, then opens the level selector
    private static void closeWorld()
    {
        Minecraft mc = Minecraft.getInstance();
        mc.level.disconnect();
        mc.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
        mc.setScreen(new TitleScreen());
        open();
    }

    //levels that come with the mod
    private static List<TimelessLevelEntry> getShippedLevels()
    {
        Path file = ModList.get().getModFileById(Echoes.MOD_ID).getFile().findResource("data", "echoes", "echoes", "timeless_levels.json");

        try
        {
            List<TimelessLevelEntry> levels = new ArrayList<>();
            for (JsonElement element : JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonArray("add"))
                levels.add(TimelessLevelEntry.CODEC.parse(JsonOps.INSTANCE, element).getOrThrow());
            return levels;
        }
        catch (IOException e)
        {
            Echoes.LOGGER.error("Could not read the levels of the mod", e);
            return List.of();
        }
    }

    public static Component getTemplateName(ResourceLocation id)
    {
        return Component.translatableWithFallback("echoes." + id.toLanguageKey(), id.getPath().substring(id.getPath().lastIndexOf('/') + 1));
    }

    //adds a copy of a built-in level to the builder levels
    public static void importTemplate(TimelessLevelEntry template)
    {
        Minecraft mc = Minecraft.getInstance();
        String name = getTemplateName(template.id()).getString();
        ECSBBuilderActionPayload payload = new ECSBBuilderActionPayload(ECSBBuilderActionPayload.Action.IMPORT_TEMPLATE, Util.NIL_UUID, name, template.id().toString(), 0);

        if (mc.player != null)
        {
            PacketDistributor.sendToServer(payload);
            return;
        }

        try
        {
            //the world itself is only made once a level is opened
            CompoundTag tag = NbtUtils.addCurrentDataVersion(new CompoundTag());
            if (hasLevels())
                tag = NbtIo.readCompressed(getLevelsFile(), NbtAccounter.unlimitedHeap());

            Files.createDirectories(getLevelsFile().getParent());
            CompoundTag data = tag.getCompound("data");
            int slot = data.getInt("next_slot");
            BuilderLevel level = new BuilderLevel(UUID.randomUUID(), slot, name, mc.getUser().getName(), BuilderLevel.getBuildableType(template.type()), 1, false, true,
                    Map.of(), LongStream.empty(), Optional.of(template.id()), 0, 0, Optional.empty(), template.weight(), template.restrictions());

            ListTag levels = data.getList("levels", Tag.TAG_COMPOUND);
            levels.add(BuilderLevel.CODEC.encodeStart(NbtOps.INSTANCE, level).getOrThrow());
            data.put("levels", levels);
            data.putInt("next_slot", slot + 1);
            tag.put("data", data);
            NbtIo.writeCompressed(tag, getLevelsFile());
        }
        catch (IOException e)
        {
            Echoes.LOGGER.error("Could not import {}", name, e);
        }

        open();
    }

    //deletes, restores or renames a level while the world isn't open
    public static void editLevel(UUID uuid, ECSBBuilderActionPayload.Action action, String name)
    {
        try
        {
            CompoundTag tag = NbtIo.readCompressed(getLevelsFile(), NbtAccounter.unlimitedHeap());
            ListTag levels = tag.getCompound("data").getList("levels", Tag.TAG_COMPOUND);

            for (int i = 0; i < levels.size(); i++)
            {
                CompoundTag level = levels.getCompound(i);
                if (level.getUUID("uuid").equals(uuid))
                {
                    if (action == ECSBBuilderActionPayload.Action.DELETE)
                        level.putUUID("deleted_in", BuilderLevel.SESSION);
                    if (action == ECSBBuilderActionPayload.Action.RESTORE)
                        level.remove("deleted_in");
                    if (action == ECSBBuilderActionPayload.Action.RENAME)
                        level.putString("name", name);
                }
            }

            NbtIo.writeCompressed(tag, getLevelsFile());
        }
        catch (IOException e)
        {
            Echoes.LOGGER.error("Could not edit a builder level", e);
        }
    }

    //moves a level to the place of another one while the world isn't open
    public static void moveLevel(UUID uuid, UUID target)
    {
        try
        {
            CompoundTag tag = NbtIo.readCompressed(getLevelsFile(), NbtAccounter.unlimitedHeap());
            ListTag levels = tag.getCompound("data").getList("levels", Tag.TAG_COMPOUND);

            int from = 0;
            int to = 0;
            for (int i = 0; i < levels.size(); i++)
            {
                if (levels.getCompound(i).getUUID("uuid").equals(uuid))
                    from = i;
                if (levels.getCompound(i).getUUID("uuid").equals(target))
                    to = i;
            }

            levels.add(to, levels.remove(from));
            NbtIo.writeCompressed(tag, getLevelsFile());
        }
        catch (IOException e)
        {
            Echoes.LOGGER.error("Could not move a builder level", e);
        }
    }

    //sends it to the server, loads the level builder world first in the main menu
    public static void send(CustomPacketPayload payload)
    {
        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null)
        {
            join(payload);
            return;
        }

        mc.setScreen(null);
        PacketDistributor.sendToServer(payload);
    }

    //loads the level builder world and sends the payload once inside
    public static void join(CustomPacketPayload payload)
    {
        Minecraft mc = Minecraft.getInstance();
        pending = payload;

        if (Files.exists(mc.getLevelSource().getLevelPath(BuilderSession.WORLD).resolve("level.dat")))
            mc.createWorldOpenFlows().openWorld(BuilderSession.WORLD, () -> mc.setScreen(new TitleScreen()));
        else
            createWorld(mc);
    }

    //flat creative world without mobs
    private static void createWorld(Minecraft mc)
    {
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);

        mc.createWorldOpenFlows().createFreshLevel(
                BuilderSession.WORLD,
                new LevelSettings(BuilderSession.WORLD, GameType.CREATIVE, false, Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT),
                WorldOptions.defaultWithRandomSeed(),
                o -> o.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(),
                new TitleScreen());
    }

    public static void tick()
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        //joined from the main menu
        if (pending != null)
        {
            PacketDistributor.sendToServer(pending);
            pending = null;
        }

        while (ECKeyMappings.BUILDER_MENU.consumeClick())
            if (isInBuilder())
                open();

        while (ECKeyMappings.BUILDER_SWITCH_SIDE.consumeClick())
            if (isInBuilder())
                PacketDistributor.sendToServer(new ECSBBuilderActionPayload(ECSBBuilderActionPayload.Action.SWITCH_SIDE));
    }
}
