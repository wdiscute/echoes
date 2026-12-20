package com.wdiscute.echoes.entity.misc.portal;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.blocks.portal.PortalBlockEntity;
import com.wdiscute.echoes.registry.ECDataEntries;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.WeakHashMap;


//wd note: i wrote 100% of this code and comments
//anyone who tells you otherwise is LYING
//im the master mather, the one who maths

/**
 * Renders the timeless portal as a solid slab whose front outline comes from an image.
 *
 * Shape images: the list comes from the {@link ECDataEntries#PORTAL_SHAPES} data entry (full texture paths including
 * .png, data/'any'/echoes/portal_shapes.json, add/remove so datapacks and modpacks can add their own). It's synced to
 * clients; each portal picks one by its UUID (same for everyone, new pick each time it opens). Images are read lazily
 * on first use and cached per renderer (the renderer is rebuilt on resource reload, so F3+T picks up image edits).
 * Each pixel is one {@link #CELL}-block cell: dark opaque pixels are
 * filled, light or transparent ones empty. The top row of the image is the top of the portal, the bottom row sits
 * right above the portal block, and it's centred horizontally on the block. The slab is {@link #DEPTH} blocks deep
 * (a single cell in z). Fixed orientation: the front face sits on the entity's plane (z 0, facing +z = the portal
 * block's facing) and the slab extends behind it to -z. The front face is the parallax window from both sides
 * (seen through the slab from behind); the back face is never drawn. From the grid ({@link Shape}), once per load:
 * - faces: surface faces merged into big rectangles (greedy rectangles for the front/back, vertical runs for
 *   left/right sides, horizontal runs for top/bottom sides), so fine cells stay cheap.
 * - edges: runs of grid lines where the surface bends. Looking at the 4 cells around a grid line segment:
 *   1 filled = convex edge, 3 = concave edge, 2 diagonal = both; 0, 4 or 2 side by side (flat plane) = no edge.
 *
 * Look: only camera-facing faces are drawn. The front/back face is the opaque parallax window (writes depth, works
 * over the sky and with shader packs). The sides, top and bottom are a translucent colour gradient, dark and opaque
 * next to the window, fading to fully transparent at the far plane. Edges are camera-facing translucent strips that
 * fade the same way.
 *
 * Parallax: each layer's UVs are the camera ray through the window projected onto a virtual plane {@code depth}
 * blocks behind it. Projection between parallel planes is affine, so per-vertex UVs are exact; all window rects
 * share the mapping, so they read as one continuous surface.
 *
 * Draw-call batching: switching render types on the shared buffer flushes it, so faces are classified first, then
 * each render type is emitted once (4 draws per portal: base + 2 star textures (several layers each) + translucent sides and edges).
 *
 * Coordinates: portal space, origin at the entity position (bottom centre of the shape, on the window plane),
 * x across, y up, z out of the front. Axis indices 0/1/2 = x/y/z. Owned by Claude; exempt from the mod's usual code style.
 */
public class TimelessPortalRenderer extends EntityRenderer<TimelessPortalEntity>
{
    // ---------------------------------------------------------------- shape

    /** Size of one shape pixel in blocks. */
    public static final float CELL = 0.1f;
    /** Thickness of the portal in blocks. */
    public static final float DEPTH = 1;

    // ---------------------------------------------------------------- look

    private static final ResourceLocation WHITE = tex("white");

    private record Layer(RenderType type, float offset, float depth, float scale, float scrollU, float scrollV, int tint)
    {
        Layer(RenderType type, float offset, float depth, float scale, float scrollU, float scrollV, float brightness)
        {
            this(type, offset, depth, scale, scrollU, scrollV, color(0xFFFFFF, brightness, 1));
        }
    }

    private static final float LAYER_OFFSET = 0.003f;

    private static final RenderType BASE = RenderType.entityCutoutNoCull(tex("portal_base"));
    private static final RenderType STARS_FAR = RenderType.entityCutoutNoCull(tex("portal_stars_far"));
    private static final RenderType STARS_NEAR = RenderType.entityCutoutNoCull(tex("portal_stars_near"));

    //offset (in LAYER_OFFSET steps) pushes the layer towards the camera, deeper layers get smaller offsets so nearer
    //ones win the depth test (cutout writes depth, so draw order doesn't matter);
    //depth = how far behind the window this layer's virtual plane is; scale = blocks per texture tile; scroll in uv/s;
    //star layers scroll in different directions (160 / 340 / 100 degrees, deep to near) so they drift apart;
    //apparent tile size ~ scale / (camera distance + depth), so deeper layers get bigger scales to keep their look;
    //brightness multiplies the texture (far layers dim so they stay subtle behind the near ones).
    //grouped by render type: consecutive layers with the same type share one draw, so star layers reusing a texture are
    //nearly free (a few quads each); only a new texture adds a draw call
    private static final Layer[] LAYERS = {
            new Layer(BASE, 0, 50f, 55f, 0.0024f, 0.001f, 1f),

            new Layer(STARS_FAR, LAYER_OFFSET * 2, 16f, 4.05f, -0.0122f, 0.0044f, 0.3f),

            new Layer(STARS_NEAR, LAYER_OFFSET * 4, 4f, 2.25f, 0.0282f, -0.0103f,0.75f),
            new Layer(STARS_NEAR, LAYER_OFFSET * 5, 1.5f, 1.25f, -0.008f, 0.0453f, 0.8f),
    };
    private static final RenderType TRANSLUCENT = RenderType.entityTranslucent(WHITE);

    //only guards the divide; the parallax is exact at any distance, a bigger clamp freezes the layers onto the window
    //plane once the camera is closer than it (they stop opening up as you approach, so they look flat)
    private static final float MIN_FACE_DIST = 0.02f;
    //how far edge strips are pulled towards the camera so faces don't clip them
    private static final float EDGE_NUDGE = 0.01f;

    private static final int RIM_COLOR = 0xC8FBFF;
    private static final float RIM_ALPHA = 0.7f;
    private static final float RIM = 0.015f;              //edge half-width

    //sides, top and bottom: colour gradient from the window plane (camera side) to the far plane,
    //fading from opaque at the window to fully transparent at the far plane (edges fade the same way)
    private static final int GRADIENT_FRONT = 0x0B2C38;   //dark, next to the parallax window
    private static final int GRADIENT_BACK = 0x2A9CA8;

    private static final int LIGHT = LightTexture.FULL_BRIGHT;
    private static final int OVERLAY = OverlayTexture.NO_OVERLAY;

    //tangent axes per face axis, consistent in world space (u horizontal, v vertical where possible)
    private static final int[] U_AXIS = {2, 0, 0};
    private static final int[] V_AXIS = {1, 2, 1};
    /** Cell size per axis in blocks. */
    private static final float[] CELL_SIZE = {CELL, CELL, DEPTH};

    // ---------------------------------------------------------------- shape geometry

    /** Raw filled grid of a shape image: [x * h + y], grid y 0 is the bottom row. */
    private record Mask(boolean[] filled, int w, int h)
    {
        /** Null (and logged) if the image is missing, unreadable or has no dark pixels. */
        static Mask read(ResourceManager resources, ResourceLocation imageRl)
        {
            try (InputStream in = resources.open(imageRl); NativeImage image = NativeImage.read(in))
            {
                int w = image.getWidth(), h = image.getHeight();
                boolean[] filled = new boolean[w * h];
                int count = 0;
                for (int x = 0; x < w; x++)
                    for (int y = 0; y < h; y++)
                    {
                        //ABGR; dark and mostly opaque = filled. image row 0 is the top, grid y 0 is the bottom
                        int c = image.getPixelRGBA(x, y);
                        int a = (c >>> 24) & 0xFF, b = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, r = c & 0xFF;
                        boolean on = a >= 128 && (r + g + b) / 3 < 128;
                        filled[x * h + (h - 1 - y)] = on;
                        if (on) count++;
                    }
                if (count == 0) throw new IllegalStateException("shape image has no dark pixels");
                return new Mask(filled, w, h);
            }
            catch (Exception e)
            {
                Echoes.LOGGER.error("Failed to load timeless portal shape {}, using a plain slab", imageRl, e);
                return null;
            }
        }
    }

    /** Grid + merged faces + edge runs, built once from a filled mask. */
    private static final class Shape
    {
        /** Grid size in cells (x, y, z); z is a single cell. */
        final int[] n = new int[3];
        /** Grid point that sits on the entity position: centred on x and z, bottom on y. */
        final float[] origin = new float[3];
        final boolean[] filled;   //[x * n[1] + y]
        /** Merged surface faces, 7 ints each: axis, sign, plane index, u0, v0, u1, v1 (grid coords on the face's tangent axes). */
        final int[] faces;
        final int faceCount;
        /** Edge runs, 5 ints each: axis, p index, q index, k0, k1 (grid coords; p/q are the other two axes in cyclic order). */
        final int[] edges;
        final int edgeCount;

        /** Reads a black and white shape image (full path with .png); falls back to {@link #slab()} if it's missing or unreadable. */
        static Shape load(ResourceManager resources, ResourceLocation imageRl)
        {
            Mask m = Mask.read(resources, imageRl);
            return m == null ? slab() : new Shape(m.filled, m.w, m.h);
        }

        /** Plain 1x2 block slab, used when no shape is configured or an image fails to load. */
        static Shape slab()
        {
            int w = 10, h = 20;
            boolean[] filled = new boolean[w * h];
            Arrays.fill(filled, true);
            return new Shape(filled, w, h);
        }

        Shape(boolean[] filled, int w, int h)
        {
            this.filled = filled;
            n[0] = w;
            n[1] = h;
            n[2] = 1;
            origin[0] = w / 2f;
            origin[1] = 0;
            origin[2] = 0.5f;

            int[] f = new int[64];
            int fc = 0;

            //front and back: greedy rectangles
            boolean[] used = new boolean[w * h];
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++)
                {
                    if (!filled2(x, y) || used[x * h + y]) continue;
                    int x1 = x;
                    while (x1 < w && filled2(x1, y) && !used[x1 * h + y])
                        x1++;
                    int y1 = y + 1;
                    grow:
                    while (y1 < h)
                    {
                        for (int xx = x; xx < x1; xx++)
                            if (!filled2(xx, y1) || used[xx * h + y1]) break grow;
                        y1++;
                    }
                    for (int xx = x; xx < x1; xx++)
                        for (int yy = y; yy < y1; yy++)
                            used[xx * h + yy] = true;

                    f = ensure(f, fc + 2, 7);
                    fc = putFace(f, fc, 2, -1, 0, x, y, x1, y1);
                    fc = putFace(f, fc, 2, 1, 1, x, y, x1, y1);
                }

            //left and right sides: vertical runs (u = z, v = y)
            for (int x = 0; x < w; x++)
                for (int sign = -1; sign <= 1; sign += 2)
                {
                    int y = 0;
                    while (y < h)
                    {
                        if (!(filled2(x, y) && !filled2(x + sign, y)))
                        {
                            y++;
                            continue;
                        }
                        int y0 = y;
                        while (y < h && filled2(x, y) && !filled2(x + sign, y))
                            y++;
                        f = ensure(f, fc + 1, 7);
                        fc = putFace(f, fc, 0, sign, x + (sign > 0 ? 1 : 0), 0, y0, 1, y);
                    }
                }

            //top and bottom: horizontal runs (u = x, v = z)
            for (int y = 0; y < h; y++)
                for (int sign = -1; sign <= 1; sign += 2)
                {
                    int x = 0;
                    while (x < w)
                    {
                        if (!(filled2(x, y) && !filled2(x, y + sign)))
                        {
                            x++;
                            continue;
                        }
                        int x0 = x;
                        while (x < w && filled2(x, y) && !filled2(x, y + sign))
                            x++;
                        f = ensure(f, fc + 1, 7);
                        fc = putFace(f, fc, 1, sign, y + (sign > 0 ? 1 : 0), x0, 0, x, 1);
                    }
                }

            faceCount = fc;
            faces = Arrays.copyOf(f, fc * 7);

            //edges: walk every grid line along each axis, group edge segments into runs
            int[] e = new int[64];
            int ec = 0;
            for (int axis = 0; axis < 3; axis++)
            {
                int pa = (axis + 1) % 3, qa = (axis + 2) % 3;
                for (int i = 0; i <= n[pa]; i++)
                    for (int j = 0; j <= n[qa]; j++)
                    {
                        int k = 0;
                        while (k < n[axis])
                        {
                            if (!isEdge(axis, i, j, k))
                            {
                                k++;
                                continue;
                            }
                            int k0 = k;
                            while (k < n[axis] && isEdge(axis, i, j, k))
                                k++;

                            e = ensure(e, ec + 1, 5);
                            int o = ec * 5;
                            e[o] = axis;
                            e[o + 1] = i;
                            e[o + 2] = j;
                            e[o + 3] = k0;
                            e[o + 4] = k;
                            ec++;
                        }
                    }
            }
            edgeCount = ec;
            edges = Arrays.copyOf(e, ec * 5);
        }

        private static int[] ensure(int[] a, int count, int stride)
        {
            return count * stride > a.length ? Arrays.copyOf(a, Math.max(a.length * 2, count * stride)) : a;
        }

        private static int putFace(int[] f, int fc, int axis, int sign, int plane, int u0, int v0, int u1, int v1)
        {
            int o = fc * 7;
            f[o] = axis;
            f[o + 1] = sign;
            f[o + 2] = plane;
            f[o + 3] = u0;
            f[o + 4] = v0;
            f[o + 5] = u1;
            f[o + 6] = v1;
            return fc + 1;
        }

        boolean filled2(int x, int y)
        {
            return x >= 0 && y >= 0 && x < n[0] && y < n[1] && filled[x * n[1] + y];
        }

        boolean filled(int x, int y, int z)
        {
            return z == 0 && filled2(x, y);
        }

        /** Whether grid line (axis; p = i, q = j) at segment k is an edge: 1 or 3 filled around it, or 2 diagonal. */
        boolean isEdge(int axis, int i, int j, int k)
        {
            int pa = (axis + 1) % 3, qa = (axis + 2) % 3;
            int[] c = new int[3];
            c[axis] = k;
            boolean[] around = new boolean[4];
            int count = 0;
            for (int di = 0; di < 2; di++)
                for (int dj = 0; dj < 2; dj++)
                {
                    c[pa] = i - 1 + di;
                    c[qa] = j - 1 + dj;
                    around[di * 2 + dj] = filled(c[0], c[1], c[2]);
                    if (around[di * 2 + dj]) count++;
                }
            if (count == 1 || count == 3) return true;
            //two filled: an edge only if diagonal (0 and 3, or 1 and 2)
            return count == 2 && around[0] == around[3];
        }
    }

    // ---------------------------------------------------------------- per frame

    private static final class Face
    {
        int axis;
        float plane, towardCam, dist, u0, v0, u1, v1;
    }

    private final ResourceManager resources;
    private final Map<ResourceLocation, Shape> shapeCache = new HashMap<>();
    private Shape fallbackShape;

    //scratch, render thread only; static so the portal block's regenerating dots share the same drawing
    private static Shape shape;                      //shape of the portal being rendered
    private static Face[] windows = new Face[0];
    private static Face[] sides = new Face[0];
    private static int windowCount, sideCount;
    //open animation grows the whole portal out of this point (portal space: 1 block above the entity's feet, on the window plane)
    private static final float[] GROW_PIVOT = {0, 1, 0};
    private static final float OPEN_TICKS = 20;
    private static final float ORIGIN_Z = 1;         //grid z that maps to portal z 0: the front face is the window, the slab extends to -z
    private static final float[] scale = new float[3];      //open animation per axis, around GROW_PIVOT
    private static final float[] cam = new float[3];
    private static final float[] p = new float[3];
    private static final float[] a0 = new float[3];
    private static final float[] a1 = new float[3];
    private static final Vector3f normal = new Vector3f();
    private static final Matrix4f bobMat = new Matrix4f();
    private static final Vector3f bobEye = new Vector3f();

    public TimelessPortalRenderer(EntityRendererProvider.Context context)
    {
        super(context);
        resources = context.getResourceManager();
        //renderer is rebuilt on resource reload: drop regen caches so image edits show up there too
        REGEN.clear();
        MASKS.clear();
    }

    /** Picks this portal's shape from the synced list by UUID. */
    private Shape selectShape(TimelessPortalEntity entity)
    {
        List<ResourceLocation> list = ECDataEntries.PORTAL_SHAPES.get();
        if (list == null || list.isEmpty())
        {
            if (fallbackShape == null) fallbackShape = Shape.slab();
            return fallbackShape;
        }

        ResourceLocation rl = list.get(Math.floorMod(entity.getUUID().hashCode(), list.size()));
        return shapeCache.computeIfAbsent(rl, o -> Shape.load(resources, o));
    }

    /** Makes sure the face pools fit the current shape. */
    private static void ensurePools()
    {
        if (windows.length < shape.faceCount)
        {
            int old = windows.length;
            windows = Arrays.copyOf(windows, shape.faceCount);
            sides = Arrays.copyOf(sides, shape.faceCount);
            for (int i = old; i < shape.faceCount; i++)
            {
                windows[i] = new Face();
                sides[i] = new Face();
            }
        }
    }

    /** Grid coordinate on an axis to portal space. */
    private static float pos(int axis, float g)
    {
        float o = axis == 2 ? ORIGIN_Z : shape.origin[axis];
        return GROW_PIVOT[axis] + ((g - o) * CELL_SIZE[axis] - GROW_PIVOT[axis]) * scale[axis];
    }

    @Override
    public void render(TimelessPortalEntity entity, float entityYaw, float partialTick, PoseStack ps, MultiBufferSource buffers, int packedLight)
    {
        //real time, so the layers scroll smoothly whatever the tps
        float time = (Util.getMillis() - START_MILLIS) / 1000f;

        Shape s;
        float open;
        if (entity.isRegenerating() || entity.dyingTicks > 0)
        {
            //closed portal block: dots of the shape, more the closer it is to reopening; removed block: dissolves to nothing
            s = regenShape(entity, partialTick);
            if (s == null) return;
            open = 1;
        }
        else
        {
            s = selectShape(entity);
            //open animation: grows from nothing at GROW_PIVOT to full size
            open = easeOutCubic(Math.min(1, (entity.openTicks + partialTick) / OPEN_TICKS));
            if (open < 0.01f) return;
        }

        draw(s, entity.getYRot(),
                Mth.lerp(partialTick, entity.xo, entity.getX()),
                Mth.lerp(partialTick, entity.yo, entity.getY()),
                Mth.lerp(partialTick, entity.zo, entity.getZ()),
                time, open, partialTick, ps, buffers);

        super.render(entity, entityYaw, partialTick, ps, buffers, packedLight);
    }

    // ---------------------------------------------------------------- regenerating (closed portal block)

    /** The shape is split into DOT x DOT cell blocks; a dot is the part of the shape inside one block. */
    private static final int DOT = 2;
    /** Dots shown right after closing (the dissolve ends here, the regen starts here). */
    private static final int MIN_DOTS = 3;

    /**
     * Per portal: its shape image, dot order (shuffled by entity UUID, same on every client) and the shape for the
     * current dot count. All dots together are exactly the full shape, so the regen ends on the open portal and the
     * dissolve starts from it.
     */
    private static final class Regen
    {
        final ResourceLocation rl;
        final Mask mask;
        final int[] order;    //dot block corners, x/y pairs in grid cells
        int count = -1;
        int dyingFrom = -1;   //dot count the dying dissolve starts from, set on its first frame
        Shape shape;

        Regen(ResourceLocation rl, Mask mask, long seed)
        {
            this.rl = rl;
            this.mask = mask;

            List<int[]> candidates = new ArrayList<>();
            for (int x = 0; x < mask.w; x += DOT)
                for (int y = 0; y < mask.h; y += DOT)
                    if (touches(x, y))
                        candidates.add(new int[]{x, y});
            Collections.shuffle(candidates, new Random(seed));

            order = new int[candidates.size() * 2];
            for (int i = 0; i < candidates.size(); i++)
            {
                order[i * 2] = candidates.get(i)[0];
                order[i * 2 + 1] = candidates.get(i)[1];
            }
        }

        int total()
        {
            return order.length / 2;
        }

        private boolean touches(int x, int y)
        {
            for (int dx = 0; dx < DOT && x + dx < mask.w; dx++)
                for (int dy = 0; dy < DOT && y + dy < mask.h; dy++)
                    if (mask.filled[(x + dx) * mask.h + y + dy]) return true;
            return false;
        }

        /** Rebuilds the shape when the dot count changes; false if there's nothing to draw. */
        boolean update(int dots)
        {
            dots = Math.min(dots, total());
            if (dots <= 0) return false;
            if (dots == count) return true;

            boolean[] filled = new boolean[mask.w * mask.h];
            for (int i = 0; i < dots; i++)
                for (int dx = 0; dx < DOT && order[i * 2] + dx < mask.w; dx++)
                    for (int dy = 0; dy < DOT && order[i * 2 + 1] + dy < mask.h; dy++)
                    {
                        int c = (order[i * 2] + dx) * mask.h + order[i * 2 + 1] + dy;
                        filled[c] = mask.filled[c];
                    }
            shape = new Shape(filled, mask.w, mask.h);
            count = dots;
            return true;
        }
    }

    private static final Map<TimelessPortalEntity, Regen> REGEN = new WeakHashMap<>();
    private static final Map<ResourceLocation, Mask> MASKS = new HashMap<>();
    /** Start of the layer animation clock; relative so the float seconds stay precise. */
    private static final long START_MILLIS = Util.getMillis();

    private static Mask slabMask()
    {
        boolean[] filled = new boolean[10 * 20];
        Arrays.fill(filled, true);
        return new Mask(filled, 10, 20);
    }

    /**
     * Shape of a regenerating portal: dots grow from {@link #MIN_DOTS} to the full shape with the block's regen
     * progress. Right after closing it first dissolves from the full shape down to that count instead. Once the block
     * is removed it dissolves from whatever it showed last down to nothing.
     */
    private Shape regenShape(TimelessPortalEntity entity, float partialTick)
    {
        ResourceLocation rl = null;
        List<ResourceLocation> list = ECDataEntries.PORTAL_SHAPES.get();
        if (list != null && !list.isEmpty())
            rl = list.get(Math.floorMod(entity.getUUID().hashCode(), list.size()));

        Regen regen = REGEN.get(entity);
        if (regen == null || !Objects.equals(regen.rl, rl))
        {
            Mask mask = rl == null ? null : MASKS.computeIfAbsent(rl, o -> Mask.read(resources, o));
            regen = new Regen(rl, mask == null ? slabMask() : mask, entity.getUUID().getLeastSignificantBits());
            REGEN.put(entity, regen);
        }

        int total = regen.total();

        //dying: last shown dots (or the full shape if it was open) down to nothing
        if (entity.dyingTicks > 0)
        {
            if (regen.dyingFrom < 0)
                regen.dyingFrom = entity.wasRegenerating && regen.count > 0 ? regen.count : total;
            float t = Math.min(1, (entity.dyingTicks + partialTick) / TimelessPortalEntity.DISSOLVE_TICKS);
            float left = Mth.lerp(easeOutCubic(t), regen.dyingFrom, 0);
            return regen.update(Math.round(left)) ? regen.shape : null;
        }

        float progress = 0;
        if (entity.level().getBlockEntity(entity.getPortalPos()) instanceof PortalBlockEntity pbe)
            progress = pbe.getRegenProgress(partialTick);

        float dots = MIN_DOTS + progress * Math.max(0, total - MIN_DOTS);

        //dissolve: full shape down to the regen dots
        if (entity.dissolveTicks > 0)
        {
            float t = 1 - Math.max(0, entity.dissolveTicks - partialTick) / TimelessPortalEntity.DISSOLVE_TICKS;
            dots = Mth.lerp(easeOutCubic(t), total, dots);
        }

        return regen.update(Math.round(dots)) ? regen.shape : null;
    }

    // ---------------------------------------------------------------- draw

    /** Draws a shape with its origin at (ox, oy, oz) in the world, which is where the pose stack must be. */
    private static void draw(Shape s, float yaw, double ox, double oy, double oz, float time, float open, float partialTick, PoseStack ps, MultiBufferSource buffers)
    {
        shape = s;
        ensurePools();
        scale[0] = open;
        scale[1] = open;
        scale[2] = open;

        //camera in portal space; same as Vec3.yRot(yaw), the inverse of the pose rotation below
        Vec3 camWorld = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double dx = camWorld.x - ox;
        double dy = camWorld.y - oy;
        double dz = camWorld.z - oz;
        if (viewBobEye(partialTick))
        {
            dx += bobEye.x;
            dy += bobEye.y;
            dz += bobEye.z;
        }
        float sin = Mth.sin(yaw * Mth.DEG_TO_RAD);
        float cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
        cam[0] = (float) (dx * cos + dz * sin);
        cam[1] = (float) dy;
        cam[2] = (float) (dz * cos - dx * sin);


        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));

        PoseStack.Pose pose = ps.last();
        //up-facing normal so entity diffuse lighting leaves it fully lit
        pose.transformNormal(0, 1, 0, normal);

        gatherFaces();

        //opaque parallax layers on the window, one render type at a time
        for (Layer layer : LAYERS)
        {
            VertexConsumer vc = buffers.getBuffer(layer.type);
            float su = time * layer.scrollU;
            float sv = time * layer.scrollV;
            for (int i = 0; i < windowCount; i++)
                parallax(vc, pose, windows[i], layer, su, sv);
        }

        //translucent: fading sides and edges (one buffer, sorted back to front by the game)
        VertexConsumer vc = buffers.getBuffer(TRANSLUCENT);
        for (int i = 0; i < sideCount; i++)
            gradientQuad(vc, pose, sides[i]);
        float pulse = 0.85f + 0.15f * Mth.sin(time * 3);
        edges(vc, pose, color(RIM_COLOR, 0.9f + 0.1f * pulse, RIM_ALPHA));

        ps.popPose();
    }

    // ---------------------------------------------------------------- faces

    /** Front z faces become parallax windows (from either side), all x / y faces gradient sides (both sides visible); back z faces are skipped. */
    private static void gatherFaces()
    {
        windowCount = 0;
        sideCount = 0;

        int[] faces = shape.faces;
        for (int f = 0; f < shape.faceCount; f++)
        {
            int o = f * 7;
            int axis = faces[o], sign = faces[o + 1];
            float plane = pos(axis, faces[o + 2]);
            float dist;
            if (axis == 2)
            {
                //the back face never renders; the front face is the window from both sides
                if (sign < 0) continue;
                sign = cam[2] >= plane ? 1 : -1;
                dist = Math.abs(cam[2] - plane);
            }
            else
            {
                //sides draw both ways (no-cull render type): their inner faces show through the see-through back
                dist = (cam[axis] - plane) * sign;
            }

            int ua = U_AXIS[axis], va = V_AXIS[axis];
            Face face = axis == 2 ? windows[windowCount++] : sides[sideCount++];
            face.axis = axis;
            face.plane = plane;
            face.towardCam = sign;
            face.dist = dist;
            face.u0 = pos(ua, faces[o + 3]);
            face.v0 = pos(va, faces[o + 4]);
            face.u1 = pos(ua, faces[o + 5]);
            face.v1 = pos(va, faces[o + 6]);
        }
    }

    private static void parallax(VertexConsumer vc, PoseStack.Pose pose, Face f, Layer layer, float su, float sv)
    {
        int ua = U_AXIS[f.axis], va = V_AXIS[f.axis];
        float k = layer.depth / Math.max(MIN_FACE_DIST, f.dist);
        float camU = cam[ua], camV = cam[va];

        //project each corner onto the plane "depth" behind the window along the camera ray
        float tu0 = (f.u0 + (f.u0 - camU) * k) / layer.scale + su;
        float tu1 = (f.u1 + (f.u1 - camU) * k) / layer.scale + su;
        float tv0 = -(f.v0 + (f.v0 - camV) * k) / layer.scale + sv;
        float tv1 = -(f.v1 + (f.v1 - camV) * k) / layer.scale + sv;

        float at = f.plane + f.towardCam * layer.offset;
        p[f.axis] = at;
        p[ua] = f.u0; p[va] = f.v0;
        vertex(vc, pose, p[0], p[1], p[2], tu0, tv0, layer.tint);
        p[ua] = f.u1; p[va] = f.v0;
        vertex(vc, pose, p[0], p[1], p[2], tu1, tv0, layer.tint);
        p[ua] = f.u1; p[va] = f.v1;
        vertex(vc, pose, p[0], p[1], p[2], tu1, tv1, layer.tint);
        p[ua] = f.u0; p[va] = f.v1;
        vertex(vc, pose, p[0], p[1], p[2], tu0, tv1, layer.tint);
    }

    /** A side face with the gradient: dark and opaque at the window plane, bright and transparent at the far plane. */
    private static void gradientQuad(VertexConsumer vc, PoseStack.Pose pose, Face f)
    {
        int ua = U_AXIS[f.axis], va = V_AXIS[f.axis];
        p[f.axis] = f.plane;
        p[ua] = f.u0; p[va] = f.v0;
        vertex(vc, pose, p[0], p[1], p[2], 0, 0, gradientColor(p[2]));
        p[ua] = f.u1; p[va] = f.v0;
        vertex(vc, pose, p[0], p[1], p[2], 1, 0, gradientColor(p[2]));
        p[ua] = f.u1; p[va] = f.v1;
        vertex(vc, pose, p[0], p[1], p[2], 1, 1, gradientColor(p[2]));
        p[ua] = f.u0; p[va] = f.v1;
        vertex(vc, pose, p[0], p[1], p[2], 0, 1, gradientColor(p[2]));
    }

    /** 0 at the front plane (z 0), 1 at the back plane. */
    private static float depthT(float z)
    {
        return Mth.clamp(Math.abs(z) / (DEPTH * scale[2]), 0, 1);
    }

    private static int gradientColor(float z)
    {
        float t = depthT(z);
        int a = (int) ((1 - t) * 255);
        int r = (int) Mth.lerp(t, (GRADIENT_FRONT >> 16) & 0xFF, (GRADIENT_BACK >> 16) & 0xFF);
        int g = (int) Mth.lerp(t, (GRADIENT_FRONT >> 8) & 0xFF, (GRADIENT_BACK >> 8) & 0xFF);
        int b = (int) Mth.lerp(t, GRADIENT_FRONT & 0xFF, GRADIENT_BACK & 0xFF);
        return a << 24 | r << 16 | g << 8 | b;
    }

    // ---------------------------------------------------------------- edges

    private static void edges(VertexConsumer vc, PoseStack.Pose pose, int rimColor)
    {
        int[] edges = shape.edges;
        for (int e = 0; e < shape.edgeCount; e++)
        {
            int o = e * 5;
            int axis = edges[o];
            int pa = (axis + 1) % 3, qa = (axis + 2) % 3;
            a0[pa] = pos(pa, edges[o + 1]);
            a0[qa] = pos(qa, edges[o + 2]);
            a0[axis] = pos(axis, edges[o + 3]);
            a1[pa] = a0[pa];
            a1[qa] = a0[qa];
            a1[axis] = pos(axis, edges[o + 4]);
            strip(vc, pose, a0, a1, RIM, fadeAlpha(rimColor, a0[2]), fadeAlpha(rimColor, a1[2]));
        }
    }

    /** Scales a colour's alpha by how close z is to the window plane. */
    private static int fadeAlpha(int argb, float z)
    {
        int a = (int) (((argb >>> 24) & 0xFF) * (1 - depthT(z)));
        return a << 24 | (argb & 0xFFFFFF);
    }

    /** Camera-facing strip of half-width {@code half} from a (colorA) to b (colorB), nudged towards the camera. */
    private static void strip(VertexConsumer vc, PoseStack.Pose pose, float[] a, float[] b, float half, int colorA, int colorB)
    {
        float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        float vx = cam[0] - (a[0] + b[0]) / 2, vy = cam[1] - (a[1] + b[1]) / 2, vz = cam[2] - (a[2] + b[2]) / 2;

        //side = dir x view, scaled to half-width
        float sx = dy * vz - dz * vy, sy = dz * vx - dx * vz, sz = dx * vy - dy * vx;
        float sl = Mth.sqrt(sx * sx + sy * sy + sz * sz);
        float vl = Mth.sqrt(vx * vx + vy * vy + vz * vz);
        if (sl < 1e-6f || vl < 1e-6f) return;
        sx *= half / sl;
        sy *= half / sl;
        sz *= half / sl;

        float nx = vx / vl * EDGE_NUDGE, ny = vy / vl * EDGE_NUDGE, nz = vz / vl * EDGE_NUDGE;

        vertex(vc, pose, a[0] - sx + nx, a[1] - sy + ny, a[2] - sz + nz, 0, 0, colorA);
        vertex(vc, pose, a[0] + sx + nx, a[1] + sy + ny, a[2] + sz + nz, 1, 0, colorA);
        vertex(vc, pose, b[0] + sx + nx, b[1] + sy + ny, b[2] + sz + nz, 1, 1, colorB);
        vertex(vc, pose, b[0] - sx + nx, b[1] - sy + ny, b[2] - sz + nz, 0, 1, colorB);
    }

    // ---------------------------------------------------------------- utils

    /**
     * View bobbing moves the eye through the projection matrix, not the camera position, so without this the parallax
     * uses the un-bobbed eye and the layers wobble with the bob. Rebuilds vanilla's bob transform
     * (GameRenderer.bobView, 1.21.1), inverts it to get the real eye in camera space, then rotates that to world space
     * into {@link #bobEye}. Returns false when bobbing is off or the camera isn't a player.
     */
    private static boolean viewBobEye(float partialTick)
    {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.bobView().get() || !(mc.getCameraEntity() instanceof Player player)) return false;

        float walk = -(player.walkDist + (player.walkDist - player.walkDistO) * partialTick);
        float bob = Mth.lerp(partialTick, player.oBob, player.bob);
        bobMat.identity()
                .translate(Mth.sin(walk * Mth.PI) * bob * 0.5f, -Math.abs(Mth.cos(walk * Mth.PI) * bob), 0)
                .rotateZ(Mth.sin(walk * Mth.PI) * bob * 3f * Mth.DEG_TO_RAD)
                .rotateX(Math.abs(Mth.cos(walk * Mth.PI - 0.2f) * bob) * 5f * Mth.DEG_TO_RAD)
                .invert();
        bobMat.transformPosition(bobEye.set(0, 0, 0));
        mc.gameRenderer.getMainCamera().rotation().transform(bobEye);
        return true;
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float v, int color)
    {
        vc.addVertex(pose, x, y, z)
                .setColor(color)
                .setUv(u, v)
                .setOverlay(OVERLAY)
                .setLight(LIGHT)
                .setNormal(normal.x, normal.y, normal.z);
    }

    private static float easeOutCubic(float t)
    {
        float i = 1 - t;
        return 1 - i * i * i;
    }

    /** ARGB with the rgb scaled by f and the given alpha (both 0..1). */
    private static int color(int rgb, float f, float alpha)
    {
        int a = (int) (alpha * 255);
        int r = (int) (((rgb >> 16) & 0xFF) * f);
        int g = (int) (((rgb >> 8) & 0xFF) * f);
        int b = (int) ((rgb & 0xFF) * f);
        return a << 24 | r << 16 | g << 8 | b;
    }

    private static ResourceLocation tex(String name)
    {
        return Echoes.rl("textures/entity/portal/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(TimelessPortalEntity entity)
    {
        return WHITE;
    }
}
