package com.wdiscute.echoes.entity.boss.sculkedtrader;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class SculkedTraderSpear
{
    public static final List<Triangle> TRIANGLES = new ArrayList<>();

    static
    {
        for (int face = -1; face <= 1; face += 2)
        {
            //left and right edges, from the guard to where the tip starts, each with a chip
            addBlade(face, -1, 0xffe3eef2, 0xffb7cbd7, new Vec2(1.5f, 8), new Vec2(2.05f, 12.2f), new Vec2(2.1f, 14.6f),
                    new Vec2(1.55f, 15.1f), new Vec2(2.2f, 15.9f), new Vec2(2.75f, 21.5f));
            addBlade(face, 1, 0xffa9bcc7, 0xff6e869b, new Vec2(1.5f, 8), new Vec2(2.1f, 12.5f), new Vec2(2.3f, 17.6f),
                    new Vec2(1.75f, 18.2f), new Vec2(2.45f, 18.7f), new Vec2(2.75f, 21.5f));

            addGem(face);
            addPlate(face);
            addGuard(face, -1);
            addGuard(face, 1);
        }

        //pommel
        addRing(0xff62788a, -14.4f, 0, -12.4f, 1.15f);
        addRing(0xffa9bcc7, -12.4f, 1.15f, -11.6f, 1.15f);
        addRing(0xffa9bcc7, -11.6f, 1.15f, -11, 0.6f);

        //shaft
        addRing(0xff1c4557, -11, 0.55f, 5, 0.55f);
        addWrap(-10.4f, 6);
        addWrap(1.2f, 4);

        //collar
        addRing(0xff62788a, 4.8f, 0.62f, 5.3f, 1.05f);
        addRing(0xff62788a, 5.3f, 1.05f, 5.9f, 1.05f);
        addRing(0xffa9bcc7, 5.9f, 1.05f, 6.6f, 0.8f);
    }

    public static void render(PoseStack.Pose pose, VertexConsumer buffer, int packedLight, int overlay)
    {
        for (Triangle triangle : TRIANGLES)
        {
            int light = packedLight;
            if (triangle.glows) light = LightTexture.FULL_BRIGHT;

            //last corner twice to make a quad
            vertex(pose, buffer, triangle.a, triangle, light, overlay);
            vertex(pose, buffer, triangle.b, triangle, light, overlay);
            vertex(pose, buffer, triangle.c, triangle, light, overlay);
            vertex(pose, buffer, triangle.c, triangle, light, overlay);
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 pos, Triangle triangle, int light, int overlay)
    {
        buffer.addVertex(pose, (float) pos.x, (float) pos.y, (float) pos.z)
                .setColor(triangle.color)
                .setUv(0, 0)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(pose, (float) triangle.normal.x, (float) triangle.normal.y, (float) triangle.normal.z);
    }

    //one side of one face, a bevel along the edge and a raised center
    private static void addBlade(int face, int side, int bevelColor, int centerColor, Vec2... edge)
    {
        for (int i = 0; i < edge.length - 1; i++)
        {
            Vec2 from = edge[i];
            Vec2 to = edge[i + 1];
            Vec3 bevelFrom = point(side * getBevelWidth(from.y), from.y, face * 0.55f);
            Vec3 bevelTo = point(side * getBevelWidth(to.y), to.y, face * 0.55f);

            addQuad(bevelColor, point(side * from.x, from.y, 0), point(side * to.x, to.y, 0), bevelTo, bevelFrom);
            addQuad(centerColor, bevelFrom, bevelTo, point(0, to.y, face * 0.72f), point(0, from.y, face * 0.72f));
        }

        //tip
        Vec2 last = edge[edge.length - 1];
        Vec3 shoulder = point(side * last.x, last.y, 0);
        Vec3 bevel = point(side * getBevelWidth(last.y), last.y, face * 0.55f);
        Vec3 ridge = point(0, 24.2f, face * 0.72f);
        addTriangle(bevelColor, shoulder, point(0, 30, 0), ridge);
        addTriangle(bevelColor, shoulder, ridge, bevel);
        addTriangle(centerColor, bevel, ridge, point(0, last.y, face * 0.72f));
    }

    //gets wider towards the tip
    private static float getBevelWidth(float length)
    {
        return 0.75f + 0.45f * (length - 8) / 13.5f;
    }

    private static void addGem(int face)
    {
        Vec3 left = point(-0.62f, 11.6f, face * 0.6f);
        Vec3 right = point(0.62f, 11.6f, face * 0.6f);
        Vec3 top = point(0, 17.5f, face * 0.66f);
        Vec3 bottom = point(0, 9.6f, face * 0.66f);
        Vec3 center = point(0, 12, face * 1.25f);

        addTriangle(0xffb4fffb, left, top, center, point(0, 12, 0), true);
        addTriangle(0xff2fe6e6, right, top, center, point(0, 12, 0), true);
        addTriangle(0xff2fe6e6, left, bottom, center, point(0, 12, 0), true);
        addTriangle(0xff21a1a1, right, bottom, center, point(0, 12, 0), true);
    }

    //sculk plate between the blade, guards and shaft
    private static void addPlate(int face)
    {
        Vec3 center = point(0, 8.2f, face * 1.35f);

        for (int side = -1; side <= 1; side += 2)
        {
            int color = 0xff15546f;
            if (side == 1) color = 0xff0e394f;

            Vec3 top = point(0, 11.2f, face * 0.75f);
            Vec3 middle = point(side * 1.6f, 9, face * 0.75f);
            Vec3 low = point(side * 1.15f, 6.9f, face * 0.7f);
            Vec3 bottom = point(0, 6.3f, face * 0.7f);

            addTriangle(color, top, middle, center);
            addTriangle(color, middle, low, center);
            addTriangle(color, low, bottom, center);

            //rim
            addQuad(0xff0b2c3d, top, middle, point(side * 1.6f, 9, 0), point(0, 11.2f, 0));
            addQuad(0xff0b2c3d, middle, low, point(side * 1.15f, 6.9f, 0), point(side * 1.6f, 9, 0));
            addQuad(0xff0b2c3d, low, bottom, point(0, 6.3f, 0), point(side * 1.15f, 6.9f, 0));
        }
    }

    //spike sweeping outwards, bright on the inside of the curve
    private static void addGuard(int face, int side)
    {
        addGuardPart(face, side, point(-0.11f, 9.6f, 0), point(0.3f, 7.9f, 0.8f), point(0.71f, 6.2f, 0),
                point(1.64f, 9.81f, 0), point(2.4f, 8.4f, 0.75f), point(3.16f, 6.99f, 0));
        addGuardPart(face, side, point(1.64f, 9.81f, 0), point(2.4f, 8.4f, 0.75f), point(3.16f, 6.99f, 0),
                point(3.88f, 10.73f, 0), point(4.6f, 9.9f, 0.55f), point(5.32f, 9.07f, 0));
        addGuardPart(face, side, point(3.88f, 10.73f, 0), point(4.6f, 9.9f, 0.55f), point(5.32f, 9.07f, 0),
                point(8.8f, 13.6f, 0), point(8.8f, 13.6f, 0), point(8.8f, 13.6f, 0));
    }

    private static void addGuardPart(int face, int side, Vec3 inner, Vec3 ridge, Vec3 outer, Vec3 nextInner, Vec3 nextRidge, Vec3 nextOuter)
    {
        Vec3 inside = mirror(inner.add(nextOuter).scale(0.5), face, side);
        inner = mirror(inner, face, side);
        ridge = mirror(ridge, face, side);
        outer = mirror(outer, face, side);
        nextInner = mirror(nextInner, face, side);
        nextRidge = mirror(nextRidge, face, side);
        nextOuter = mirror(nextOuter, face, side);

        addTriangle(0xffc4d0d4, inner, nextInner, nextRidge, inside, false);
        addTriangle(0xffc4d0d4, inner, nextRidge, ridge, inside, false);
        addTriangle(0xff62788a, outer, nextOuter, nextRidge, inside, false);
        addTriangle(0xff62788a, outer, nextRidge, ridge, inside, false);
    }

    //cloth bands around the shaft
    private static void addWrap(float start, int bands)
    {
        for (int i = 0; i < bands; i++)
        {
            float from = start + 0.82f * i;
            int color = 0xff8fa5b0;
            if (i % 2 == 1) color = 0xffb9cbd2;

            addRing(color, from, 0.66f, from + 0.6f, 0.82f);
            addRing(0xff8fa5b0, from + 0.6f, 0.82f, from + 0.82f, 0.66f);
        }
    }

    //6 sided ring around the shaft
    private static void addRing(int color, float fromLength, float fromRadius, float toLength, float toRadius)
    {
        for (int i = 0; i < 6; i++)
        {
            double angle = Math.PI * i / 3;
            double next = Math.PI * (i + 1) / 3;

            addQuad(color,
                    point((float) Math.cos(angle) * fromRadius, fromLength, (float) Math.sin(angle) * fromRadius),
                    point((float) Math.cos(next) * fromRadius, fromLength, (float) Math.sin(next) * fromRadius),
                    point((float) Math.cos(next) * toRadius, toLength, (float) Math.sin(next) * toRadius),
                    point((float) Math.cos(angle) * toRadius, toLength, (float) Math.sin(angle) * toRadius));
        }
    }

    //in model pixels, length goes from the hand to the tip
    private static Vec3 point(float width, float length, float thickness)
    {
        return new Vec3(width / 16, (thickness - 1) / 16, -length / 16);
    }

    private static Vec3 mirror(Vec3 pos, int face, int side)
    {
        return new Vec3(pos.x * side, (pos.y + 1 / 16f) * face - 1 / 16f, pos.z);
    }

    private static void addQuad(int color, Vec3 a, Vec3 b, Vec3 c, Vec3 d)
    {
        addTriangle(color, a, b, c);
        addTriangle(color, a, c, d);
    }

    //faces away from the middle of the spear
    private static void addTriangle(int color, Vec3 a, Vec3 b, Vec3 c)
    {
        addTriangle(color, a, b, c, new Vec3(0, -1 / 16f, (a.z + b.z + c.z) / 3), false);
    }

    private static void addTriangle(int color, Vec3 a, Vec3 b, Vec3 c, Vec3 inside, boolean glows)
    {
        Vec3 normal = b.subtract(a).cross(c.subtract(a));

        //no area, where shapes end in a point
        if (normal.length() < 0.0000001) return;

        if (normal.dot(a.add(b).add(c).scale(1 / 3f).subtract(inside)) < 0)
            normal = normal.reverse();

        TRIANGLES.add(new Triangle(a, b, c, normal.scale(1 / normal.length()), color, glows));
    }

    public record Triangle(Vec3 a, Vec3 b, Vec3 c, Vec3 normal, int color, boolean glows)
    {

    }
}
