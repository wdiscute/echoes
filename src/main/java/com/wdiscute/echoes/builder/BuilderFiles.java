package com.wdiscute.echoes.builder;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.restrictions.Restriction;
import com.wdiscute.echoes.timeless.TimelessInstance;
import com.wdiscute.echoes.timeless.TimelessLevelEntry;
import com.wdiscute.echoes.timeless.type.DefaultTimelessType;
import com.wdiscute.echoes.timeless.type.TimelessType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.FMLPaths;

import javax.annotation.Nullable;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class BuilderFiles
{
    //level.json of an exported level
    public record Info(String name, String author, TimelessType type, Map<Block, Block> pairs, int weight, List<Restriction> restrictions)
    {
        public static final Codec<Info> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        Codec.STRING.fieldOf("name").forGetter(Info::name),
                        Codec.STRING.fieldOf("author").forGetter(Info::author),
                        BuilderLevel.TYPE_CODEC.fieldOf("type").forGetter(Info::type),
                        BuilderLevel.PAIRS_CODEC.optionalFieldOf("pairs", Map.of()).forGetter(Info::pairs),
                        Codec.INT.optionalFieldOf("weight", 10).forGetter(Info::weight),
                        Restriction.CODEC.listOf().optionalFieldOf("restrictions", BuilderLevel.getDefaultRestrictions()).forGetter(Info::restrictions)
                ).apply(instance, Info::new)
        );
    }

    //fills a structure with one side of the level
    public static void fillTemplate(ServerLevel sl, StructureTemplate template, BoundingBox bounds, boolean sculk)
    {
        BlockPos corner = new BlockPos(bounds.minX(), bounds.minY(), bounds.minZ());
        if (sculk)
            corner = BuilderLevel.getTwin(corner);

        template.fillFromWorld(sl, corner, new Vec3i(bounds.getXSpan(), bounds.getYSpan(), bounds.getZSpan()), false, Blocks.AIR);
    }

    //zip with the level, works as a datapack and as a resource pack for its name
    public static byte[] export(ServerLevel sl, BuilderLevel level, BoundingBox bounds) throws IOException
    {
        ResourceLocation id = level.getId();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try (ZipOutputStream zip = new ZipOutputStream(bytes))
        {
            //pack.mcmeta
            JsonObject pack = new JsonObject();
            pack.addProperty("pack_format", 48);
            JsonArray formats = new JsonArray();
            formats.add(34);
            formats.add(48);
            pack.add("supported_formats", formats);
            pack.addProperty("description", level.name + " by " + level.author);
            JsonObject mcmeta = new JsonObject();
            mcmeta.add("pack", pack);
            writeJson(zip, "pack.mcmeta", mcmeta);

            //level.json
            Info info = new Info(level.name, level.author, level.type, level.pairs, level.weight, level.restrictions);
            writeJson(zip, "level.json", Info.CODEC.encodeStart(JsonOps.INSTANCE, info).getOrThrow());

            //structures
            for (String layer : List.of("prisma", "sculk"))
            {
                StructureTemplate template = new StructureTemplate();
                fillTemplate(sl, template, bounds, layer.equals("sculk"));

                ByteArrayOutputStream nbt = new ByteArrayOutputStream();
                NbtIo.writeCompressed(template.save(new CompoundTag()), nbt);
                write(zip, "data/echoes/structure/" + id.getPath() + "/" + layer + ".nbt", nbt.toByteArray());
            }

            //level entry
            JsonArray add = new JsonArray();
            add.add(TimelessLevelEntry.CODEC.encodeStart(sl.registryAccess().createSerializationContext(JsonOps.INSTANCE), level.getEntry()).getOrThrow());
            JsonObject levels = new JsonObject();
            levels.add("add", add);
            writeJson(zip, "data/echoes/echoes/timeless_levels.json", levels);

            //name
            JsonObject lang = new JsonObject();
            lang.addProperty("echoes." + id.toLanguageKey(), level.name);
            writeJson(zip, "assets/echoes/lang/en_us.json", lang);
        }

        return bytes.toByteArray();
    }

    //structures in the source of the mod
    private static Path getModFolder()
    {
        return FMLPaths.GAMEDIR.get().resolve("../src/main/resources/data/echoes/structure");
    }

    //only in the development environment
    public static boolean canSaveToMod()
    {
        if (FMLLoader.isProduction()) return false;
        return Files.isDirectory(getModFolder());
    }

    //saves the level over the built-in one with the same name
    public static void saveToMod(ServerLevel sl, BuilderLevel level, BoundingBox bounds) throws IOException
    {
        for (String layer : List.of("prisma", "sculk"))
        {
            //also updates the structure in the running game
            ResourceLocation id = level.getId().withSuffix("/" + layer);
            StructureTemplate template = sl.getStructureManager().getOrCreate(id);
            fillTemplate(sl, template, bounds, layer.equals("sculk"));

            Path path = getModFolder().resolve(id.getPath() + ".nbt");
            Files.createDirectories(path.getParent());
            NbtIo.writeCompressed(template.save(new CompoundTag()), path);
        }
    }

    private static void writeJson(ZipOutputStream zip, String path, JsonElement json) throws IOException
    {
        write(zip, path, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(json).getBytes(StandardCharsets.UTF_8));
    }

    private static void write(ZipOutputStream zip, String path, byte[] bytes) throws IOException
    {
        zip.putNextEntry(new ZipEntry(path));
        zip.write(bytes);
        zip.closeEntry();
    }

    //makes a level from an exported zip, null if it isn't one
    public static @Nullable BuilderLevel importLevel(ServerLevel sl, byte[] bytes)
    {
        Info info = null;
        StructureTemplate prisma = null;
        StructureTemplate sculk = null;

        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes)))
        {
            ZipEntry entry = zip.getNextEntry();
            while (entry != null)
            {
                String path = entry.getName();

                if (path.equals("level.json"))
                    info = Info.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(new String(readEntry(zip), StandardCharsets.UTF_8))).getOrThrow();

                if (path.endsWith("/prisma.nbt"))
                    prisma = readTemplate(sl, readEntry(zip));

                if (path.endsWith("/sculk.nbt"))
                    sculk = readTemplate(sl, readEntry(zip));

                entry = zip.getNextEntry();
            }
        }
        catch (Exception e)
        {
            Echoes.LOGGER.error("Could not read level file", e);
            return null;
        }

        if (info == null) return null;
        if (prisma == null) return null;
        if (!fits(prisma)) return null;
        if (sculk != null && !fits(sculk)) return null;

        BuilderLevel level = BuilderManager.get(sl.getServer()).create(info.name, info.author, info.type);
        level.copyEntry(new TimelessLevelEntry(level.getId(), info.weight, info.restrictions, info.type));
        level.pairs.putAll(info.pairs);
        place(sl, level, prisma, sculk);
        return level;
    }

    //32 mb per file
    private static byte[] readEntry(ZipInputStream zip) throws IOException
    {
        byte[] bytes = zip.readNBytes(32 * 1024 * 1024);
        if (zip.read() != -1)
            throw new IOException("File too big");
        return bytes;
    }

    private static StructureTemplate readTemplate(ServerLevel sl, byte[] bytes) throws IOException
    {
        return sl.getStructureManager().readStructure(NbtIo.readCompressed(new ByteArrayInputStream(bytes), NbtAccounter.create(512 * 1024 * 1024)));
    }

    private static boolean fits(StructureTemplate template)
    {
        Vec3i size = template.getSize();
        if (size.getX() < 1) return false;
        if (size.getY() < 1) return false;
        if (size.getZ() < 1) return false;
        return size.getX() <= 900 && size.getY() <= 384 && size.getZ() <= 900;
    }

    //copies a level from the mod or a datapack, null if it has no structure
    public static @Nullable BuilderLevel copyTimelessLevel(ServerLevel sl, ResourceLocation id, String name, String author)
    {
        StructureTemplateManager manager = sl.getStructureManager();
        Optional<StructureTemplate> prisma = manager.get(id.withSuffix("/prisma"));
        if (prisma.isEmpty()) return null;

        BuilderLevel level = BuilderManager.get(sl.getServer()).create(name, author, new DefaultTimelessType());
        TimelessLevelEntry entry = TimelessLevelEntry.get(id);
        if (entry != null)
            level.copyEntry(entry);

        place(sl, level, prisma.get(), manager.get(id.withSuffix("/sculk")).orElse(null));
        return level;
    }

    //places the blocks of an imported built-in level the first time it's needed
    public static void placeBuiltIn(ServerLevel sl, BuilderLevel level)
    {
        if (level.template.isEmpty()) return;
        if (!level.chunks.isEmpty()) return;

        StructureTemplateManager manager = sl.getStructureManager();
        Optional<StructureTemplate> prisma = manager.get(level.template.get().withSuffix("/prisma"));
        if (prisma.isEmpty()) return;

        place(sl, level, prisma.get(), manager.get(level.template.get().withSuffix("/sculk")).orElse(null));
    }

    //places both sides around the middle of the level's slot, mirrors the prisma side without a sculk one
    public static void place(ServerLevel sl, BuilderLevel level, StructureTemplate prisma, @Nullable StructureTemplate sculk)
    {
        BuilderManager manager = BuilderManager.get(sl.getServer());
        Vec3i size = prisma.getSize();
        BlockPos center = level.getCenter();
        int y = Mth.clamp(center.getY() - size.getY() / 2, sl.getMinBuildHeight(), sl.getMaxBuildHeight() - size.getY());
        BlockPos corner = new BlockPos(center.getX() - size.getX() / 2, y, center.getZ() - size.getZ() / 2);

        manager.paused = sculk != null;
        placeTemplate(sl, prisma, corner);
        if (sculk != null)
            placeTemplate(sl, sculk, BuilderLevel.getTwin(corner));
        manager.paused = false;

        BuilderMirror.applyChanges(sl);
    }

    private static void placeTemplate(ServerLevel sl, StructureTemplate template, BlockPos corner)
    {
        template.placeInWorld(sl, corner, corner, new StructurePlaceSettings().setKnownShape(true), sl.getRandom(), TimelessInstance.FLAGS);
    }
}
