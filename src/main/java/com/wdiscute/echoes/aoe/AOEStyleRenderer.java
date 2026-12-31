package com.wdiscute.echoes.aoe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.compat.IrisCompat;
import com.wdiscute.utils.Utils;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class AOEStyleRenderer
{
    //u goes around the shape (0 to 1), s goes along the fill in blocks
    static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    static final float OUTLINE = 0.12f;
    static final float GLOW = 0.8f;

    final AbstractAOE<?> aoe;
    final PoseStack.Pose pose;
    final MultiBufferSource bufferSource;
    final boolean shaders;
    final float span;
    final float time;
    final float progress;
    //fades everything out after triggering
    final float fade;

    //colors
    final int fill;
    final int bright;
    final int light;
    final int dark;

    VertexConsumer buffer;
    float textureScale = 1;
    float textureOffset = 0;

    public AOEStyleRenderer(AbstractAOE<?> aoe, PoseStack.Pose pose, MultiBufferSource bufferSource, float partial)
    {
        this.aoe = aoe;
        this.pose = pose;
        this.bufferSource = bufferSource;
        this.shaders = IrisCompat.isShaderPackInUse();
        this.span = aoe.getSpan();
        this.time = aoe.tickCount + partial * aoe.speed;
        this.progress = aoe.getProgress(partial);
        this.fade = aoe.getFillAlpha(partial) / 255f;

        this.fill = FastColor.ARGB32.lerp(0.25f, aoe.color, 0xff000000);
        this.bright = FastColor.ARGB32.lerp(0.1f, aoe.color, 0xffffffff);
        this.light = FastColor.ARGB32.lerp(0.35f, aoe.color, 0xffffffff);
        this.dark = FastColor.ARGB32.lerp(0.78f, aoe.color, 0xff000000);
    }

    public void render()
    {
        texture(WHITE, 1, 0);

        if (aoe.style == AOEStyle.EDGE_FADE)
            renderEdgeFade();
        else if (aoe.style == AOEStyle.GLOW_FRONT)
            renderGlowFront();
        else if (aoe.style == AOEStyle.CLOSING_IN)
            renderClosingIn();
        else if (aoe.style == AOEStyle.RIPPLES)
            renderRipples();
        else if (aoe.style == AOEStyle.HAZARD)
            renderHazard();
        else if (aoe.style == AOEStyle.SCULK)
            renderSculk();
        else if (aoe.style == AOEStyle.PRISMA)
            renderPrisma();

        texture(WHITE, 1, 0);

        //flash on hit
        float flash = 1 - (time - aoe.duration) / AbstractAOE.FADE_TICKS;
        if (progress >= 1 && flash > 0)
            band(0, span, light, 0.55f * flash, 0.55f * flash);

        //dark line inside the outline
        renderOutline(OUTLINE, OUTLINE * 2, dark, 0.85f);
        renderOutline(0, OUTLINE, light, 0.95f);
    }

    private void renderEdgeFade()
    {
        //gets stronger as it fills
        edgeFade(span, 0.06f, 0.3f + 0.6f * progress);
        edgeFade(span * progress, 0.15f, 0.25f);
    }

    private void renderGlowFront()
    {
        float front = span * progress;
        band(0, span, aoe.color, 0.16f, 0.16f);
        band(0, front, fill, 0.5f, 0.5f);
        renderGlow(front, 1, 0.85f);
    }

    private void renderClosingIn()
    {
        float front = span * (1 - progress);
        band(0, span, aoe.color, 0.14f, 0.14f);
        band(front, span, fill, 0.5f, 0.5f);
        renderGlow(front, -1, 0.85f);
    }

    private void renderRipples()
    {
        float front = span * progress;
        band(0, span, aoe.color, 0.12f, 0.12f);
        band(0, front, aoe.color, 0.18f, 0.18f);

        //waves 1.6 blocks apart moving outwards
        float strength = 0.2f + 0.65f * progress;
        float start = time * 0.16f % 1.6f;
        for (float wave = start; wave < span + 1.6f; wave += 1.6f)
        {
            //weaker ahead of the front
            float alpha = strength;
            if (wave > front) alpha = strength * 0.35f;

            //fades in towards the wave
            for (int i = 0; i < 6; i++)
            {
                float a = i / 6f;
                float b = (i + 1) / 6f;
                band(wave - 1.6f * (1 - a), wave - 1.6f * (1 - b), bright, alpha * a * a * a, alpha * b * b * b);
            }
        }
    }

    private void renderHazard()
    {
        float front = span * progress;
        band(0, span, aoe.color, 0.12f, 0.12f);
        band(0, front, fill, 0.25f, 0.25f);

        //sliding stripes, 2 blocks per texture
        texture(Echoes.rl("textures/entity/aoe/stripes.png"), 0.5f, time * 0.02f % 1);
        band(0, front, aoe.color, 0.55f, 0.55f);
        band(front, span, aoe.color, 0.14f, 0.14f);

        texture(WHITE, 1, 0);
        renderGlow(front, 1, 0.4f);
    }

    private void renderSculk()
    {
        //soft front that ends past the border
        float front = Mth.lerp(progress, -0.8f, span + 0.5f);
        float from = front - 0.5f;
        float to = front + 0.8f;

        //dark ground
        band(0, from, 0xff030b0f, 0.8f, 0.8f);
        gradient(from, to, 0xff030b0f, 0.8f, 0.3f);
        band(to, span, 0xff030b0f, 0.3f, 0.3f);

        //pulsing veins, 8 blocks per texture
        float veins = 0.8f + 0.15f * Mth.sin(time * 0.25f);
        texture(Echoes.rl("textures/entity/aoe/veins.png"), 0.125f, 0);
        band(0, from, bright, veins, veins);
        gradient(from, to, bright, veins, 0.15f);
        band(to, span, bright, 0.15f, 0.15f);
    }

    private void renderPrisma()
    {
        //rows of triangles, both about 1.2 blocks big
        int rows = Math.max(1, Math.round(span / 1.1f));
        for (int row = 0; row < rows; row++)
        {
            int innerCount = getFacetCount(row, rows);
            int outerCount = getFacetCount(row + 1, rows);
            int inner = 0;
            int outer = 0;

            //walk both edges of the row, always moving the one that is behind
            while (inner < innerCount || outer < outerCount)
            {
                Vec3 a = getFacetCorner(row, rows, inner, innerCount);
                Vec3 b = getFacetCorner(row + 1, rows, outer, outerCount);
                float random = random(row * 57 + inner, outer);

                boolean moveOuter = (outer + 1) * innerCount <= (inner + 1) * outerCount;
                if (moveOuter)
                {
                    outer++;
                    renderFacet(a, b, getFacetCorner(row + 1, rows, outer, outerCount), (row + 0.66f) / rows, random);
                }
                else
                {
                    inner++;
                    renderFacet(a, b, getFacetCorner(row, rows, inner, innerCount), (row + 0.33f) / rows, random);
                }
            }
        }
    }

    private int getFacetCount(int row, int rows)
    {
        return Math.max(1, Math.round(aoe.getArcLength(span * row / rows) / 1.3f));
    }

    //corners inside the shape are moved around a bit
    private Vec3 getFacetCorner(int row, int rows, int index, int count)
    {
        float u = index;
        float s = row;

        //first and last corner are the same on closed shapes
        int seed = index;
        if (aoe.isClosed()) seed = index % count;

        if (row > 0 && row < rows)
        {
            s += (random(row, seed) - 0.5f) * 0.4f;
            if (aoe.isClosed() || (index > 0 && index < count))
                u += (random(seed, row + 31) - 0.5f) * 0.5f;
        }

        return aoe.getPoint(u / count, span * s / rows);
    }

    private void renderFacet(Vec3 a, Vec3 b, Vec3 c, float position, float random)
    {
        //lights up around when the front gets there
        float distance = span * (progress - position) + (random - 0.5f) * 2.4f * (1 - progress);
        float on = Mth.clamp(distance * 4 + 0.5f, 0, 1);

        int color = FastColor.ARGB32.lerp(random * 0.45f * on, aoe.color, 0xffffffff);
        float alpha = Mth.lerp(on, 0.1f + 0.1f * random, 0.35f + 0.4f * random);
        vertex(a, color, alpha);
        vertex(b, color, alpha);
        vertex(c, color, alpha);
        vertex(c, color, alpha);

        //edges
        float edge = 0.2f + 0.5f * on;
        Vec3 center = a.add(b).add(c).scale(1 / 3f);
        renderFacetEdge(a, b, center, edge);
        renderFacetEdge(b, c, center, edge);
        renderFacetEdge(c, a, center, edge);
    }

    private void renderFacetEdge(Vec3 a, Vec3 b, Vec3 center, float alpha)
    {
        vertex(a, light, alpha);
        vertex(b, light, alpha);
        vertex(b.lerp(center, 0.08), light, alpha);
        vertex(a.lerp(center, 0.08), light, alpha);
    }

    //short glow ahead of the front and a longer one behind it, direction is 1 outwards or -1 inwards
    private void renderGlow(float front, int direction, float alpha)
    {
        for (int i = 0; i < 8; i++)
        {
            float a = i / 4f;
            float b = (i + 1) / 4f;
            float alphaA = alpha * (float) Math.exp(-a * a);
            float alphaB = alpha * (float) Math.exp(-b * b);
            if (i == 7) alphaB = 0;

            gradient(front - a * GLOW * direction, front - b * GLOW * direction, bright, alphaA, alphaB);
            gradient(front + a * GLOW * 0.55f * direction, front + b * GLOW * 0.55f * direction, bright, alphaA, alphaB);
        }
    }

    //from and to are the distances to the border
    private void renderOutline(float from, float to, int color, float alpha)
    {
        band(span - to, span - from, color, alpha, alpha);

        if (aoe.hasInnerEdge())
            band(from, to, color, alpha, alpha);

        if (!aoe.isClosed())
        {
            renderSide(0, 0.01f, from, to, color, alpha);
            renderSide(1, 0.99f, from, to, color, alpha);
        }
    }

    //straight side of a cone or line, inside is a u next to it
    private void renderSide(float u, float inside, float from, float to, int color, float alpha)
    {
        Vec3 start = aoe.getPoint(u, 0);
        Vec3 end = aoe.getPoint(u, span);
        Vec3 along = end.subtract(start).normalize();
        Vec3 inward = aoe.getPoint(inside, span).subtract(end);
        inward = inward.subtract(along.scale(inward.dot(along))).normalize();

        //starts further in so both sides meet at the tip
        Vec3 offset = inward.add(along.scale(aoe.getTipInset()));

        vertex(start.add(offset.scale(from)), color, alpha);
        vertex(end.add(inward.scale(from)), color, alpha);
        vertex(end.add(inward.scale(to)), color, alpha);
        vertex(start.add(offset.scale(to)), color, alpha);
    }

    //band between two distances in any order
    private void gradient(float a, float b, int color, float alphaA, float alphaB)
    {
        if (a < b)
            band(a, b, color, alphaA, alphaB);
        else
            band(b, a, color, alphaB, alphaA);
    }

    //fills between two distances, cut to the shape
    private void band(float from, float to, int color, float alphaFrom, float alphaTo)
    {
        float start = Math.max(0, from);
        float end = Math.min(span, to);
        if (start >= end) return;

        float alphaStart = Mth.lerp((start - from) / (to - from), alphaFrom, alphaTo);
        float alphaEnd = Mth.lerp((end - from) / (to - from), alphaFrom, alphaTo);

        int segments = aoe.getSegments();
        for (int i = 0; i < segments; i++)
        {
            float u = (float) i / segments;
            float next = (float) (i + 1) / segments;

            vertex(aoe.getPoint(u, start), color, alphaStart);
            vertex(aoe.getPoint(u, end), color, alphaEnd);
            vertex(aoe.getPoint(next, end), color, alphaEnd);
            vertex(aoe.getPoint(next, start), color, alphaStart);
        }
    }

    //fills up to a distance, edge is the extra alpha next to the border
    private void edgeFade(float to, float alpha, float edge)
    {
        int rows = Mth.ceil(to / 0.4f);

        //more columns on shapes with straight sides
        int columns = aoe.getSegments();
        if (!aoe.isClosed()) columns *= Mth.ceil(24f / columns);

        for (int row = 0; row < rows; row++)
        {
            float start = to * row / rows;
            float end = to * (row + 1) / rows;

            for (int i = 0; i < columns; i++)
            {
                float u = (float) i / columns;
                float next = (float) (i + 1) / columns;

                edgeFadeVertex(u, start, alpha, edge);
                edgeFadeVertex(u, end, alpha, edge);
                edgeFadeVertex(next, end, alpha, edge);
                edgeFadeVertex(next, start, alpha, edge);
            }
        }
    }

    private void edgeFadeVertex(float u, float s, float alpha, float edge)
    {
        float distance = Math.min(span - s, aoe.getSideDistance(u, s));
        if (aoe.hasInnerEdge()) distance = Math.min(distance, s);

        vertex(aoe.getPoint(u, s), aoe.color, alpha + edge * (float) Math.exp(-distance / GLOW));
    }

    private void texture(ResourceLocation texture, float scale, float offset)
    {
        buffer = bufferSource.getBuffer(AOERenderType.AOE.apply(texture));
        textureScale = scale;
        textureOffset = offset;
    }

    private void vertex(Vec3 pos, int color, float alpha)
    {
        //shader packs wash out low alphas
        float a = alpha;
        if (shaders) a = (float) Math.pow(alpha, 0.6);

        buffer.addVertex(pose, (float) pos.x, 0f, (float) pos.z)
                .setColor(Utils.intToRed(color), Utils.intToGreen(color), Utils.intToBlue(color), (int) (255 * a * fade))
                .setUv((float) pos.x * textureScale + textureOffset, (float) pos.z * textureScale)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0f, 1f, 0f);
    }

    //same 0 to 1 number for the same input
    private static float random(int a, int b)
    {
        return Mth.frac(Mth.sin(a * 12.9898f + b * 78.233f) * 437.5453f);
    }
}
