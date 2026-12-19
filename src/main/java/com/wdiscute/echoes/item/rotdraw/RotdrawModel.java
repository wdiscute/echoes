package com.wdiscute.echoes.item.rotdraw;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.wdiscute.echoes.Echoes;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public class RotdrawModel
{
    public static final ResourceLocation TEXTURE = Echoes.rl("textures/entity/rotdraw.png");

    //cubes from the blockbench model, in block model pixels
    public static final List<Cube> LIMBS = List.of(
            new Cube(4.60914F, -6.8589F, 6.25F, 6.60914F, -5.3589F, 7.75F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, 67.5F).north(20, 30, 22, 31.5F).east(3, 32, 4.5F, 33.5F).south(30, 20, 32, 21.5F).west(6, 32, 7.5F, 33.5F).up(22, 30, 24, 31.5F).down(30, 22, 32, 23.5F),
            new Cube(6.0809F, -6.88391F, 5.94987F, 8.0809F, -5.30891F, 7.94987F).pivot(7.0172F, 0, 7.00183F).rotation(0, -45, 67.5F).north(31, 2, 33, 3.5F).east(31, 4, 33, 5.5F).south(31, 6, 33, 7.5F).west(31, 8, 33, 9.5F).up(12, 27, 14, 29).down(27, 12, 29, 14),
            new Cube(1.75377F, -6.57918F, 6.5F, 7.25377F, -5.57918F, 7.5F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, 67.5F).north(24, 23, 29.5F, 24).east(33, 13, 34, 14).south(3, 25, 8.5F, 26).west(33, 21, 34, 22).up(9, 25, 14.5F, 26).down(15, 25, 20.5F, 26),
            new Cube(2.44757F, -8.37399F, 6.5F, 7.94757F, -7.37399F, 7.5F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, 22.5F).north(21, 25, 26.5F, 26).east(33, 24, 34, 25).south(25, 24, 30.5F, 25).west(33, 25, 34, 26).up(3, 26, 8.5F, 27).down(9, 26, 14.5F, 27),
            new Cube(4.44757F, -8.62399F, 6.25F, 5.44757F, -7.12399F, 7.75F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, 22.5F).north(22, 32, 23, 33.5F).east(8, 32, 9.5F, 33.5F).south(23, 32, 24, 33.5F).west(10, 32, 11.5F, 33.5F).up(33, 5, 34, 6.5F).down(33, 7, 34, 8.5F),
            new Cube(2, -9.48528F, 6.5F, 6, -8.48528F, 7.5F).north(14, 27, 18, 28).east(26, 33, 27, 34).south(18, 27, 22, 28).west(27, 33, 28, 34).up(22, 27, 26, 28).down(27, 25, 31, 26),
            new Cube(2.92077F, -3.55459F, 6.5F, 6.42077F, -3.50459F, 7.5F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, 67.5F).north(32, 28, 35.5F, 28.5F).east(33, 31, 34, 31.5F).south(33, 2, 36.5F, 2.5F).west(32, 33, 33, 33.5F).up(29, 10, 32.5F, 11).down(29, 11, 32.5F, 12),
            new Cube(3.13406F, -5.41009F, 6.5F, 6.63406F, -5.36009F, 7.5F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, 22.5F).north(33, 3, 36.5F, 3.5F).east(33, 32, 34, 32.5F).south(33, 4, 36.5F, 4.5F).west(33, 33, 34, 33.5F).up(29, 12, 32.5F, 13).down(29, 13, 32.5F, 14),
            new Cube(4.93026F, -7.42922F, 6.5F, 4.98026F, -4.42922F, 7.5F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, 22.5F).north(24, 33, 24.5F, 36).east(0, 31, 1, 34).south(25, 33, 25.5F, 36).west(5, 31, 6, 34).up(0, 34, 0.5F, 35).down(34, 0, 34.5F, 1),
            new Cube(1.25F, -9.73528F, 6.25F, 3.75F, -8.23528F, 7.75F).north(1, 28, 3.5F, 29.5F).east(12, 32, 13.5F, 33.5F).south(28, 2, 30.5F, 3.5F).west(14, 32, 15.5F, 33.5F).up(28, 5, 30.5F, 6.5F).down(6, 28, 8.5F, 29.5F),
            new Cube(-4.34116F, -3.34875F, 6.2F, -2.34116F, -1.34875F, 7.825F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, 45).north(26, 27, 28, 29).east(31, 24, 32.5F, 26).south(28, 0, 30, 2).west(25, 31, 26.5F, 33).up(27, 31, 29, 32.5F).down(29, 31, 31, 32.5F),
            new Cube(4.44757F, 7.12399F, 6.25F, 5.44757F, 8.62399F, 7.75F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, -22.5F).north(22, 33.5F, 23, 32).east(8, 33.5F, 9.5F, 32).south(23, 33.5F, 24, 32).west(10, 33.5F, 11.5F, 32).up(33, 8.5F, 34, 7).down(33, 6.5F, 34, 5),
            new Cube(4.93026F, 4.42922F, 6.5F, 4.98026F, 7.42922F, 7.5F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, -22.5F).north(24, 36, 24.5F, 33).east(0, 34, 1, 31).south(25, 36, 25.5F, 33).west(5, 34, 6, 31).up(34, 1, 34.5F, 0).down(0, 35, 0.5F, 34),
            new Cube(3.13406F, 5.36009F, 6.5F, 6.63406F, 5.41009F, 7.5F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, -22.5F).north(33, 3.5F, 36.5F, 3).east(33, 32.5F, 34, 32).south(33, 4.5F, 36.5F, 4).west(33, 33.5F, 34, 33).up(29, 14, 32.5F, 13).down(29, 13, 32.5F, 12),
            new Cube(2.92077F, 3.50459F, 6.5F, 6.42077F, 3.55459F, 7.5F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, -67.5F).north(32, 28.5F, 35.5F, 28).east(33, 31.5F, 34, 31).south(33, 2.5F, 36.5F, 2).west(32, 33.5F, 33, 33).up(29, 12, 32.5F, 11).down(29, 11, 32.5F, 10),
            new Cube(-4.34116F, 1.34875F, 6.2F, -2.34116F, 3.34875F, 7.825F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, -45).north(26, 29, 28, 27).east(31, 26, 32.5F, 24).south(28, 2, 30, 0).west(25, 33, 26.5F, 31).up(29, 32.5F, 31, 31).down(27, 32.5F, 29, 31),
            new Cube(6.0809F, 5.30891F, 5.94987F, 8.0809F, 6.88391F, 7.94987F).pivot(7.0172F, 0, 7.00183F).rotation(0, -45, -67.5F).north(31, 3.5F, 33, 2).east(31, 5.5F, 33, 4).south(31, 7.5F, 33, 6).west(31, 9.5F, 33, 8).up(27, 14, 29, 12).down(12, 29, 14, 27),
            new Cube(4.60914F, 5.3589F, 6.25F, 6.60914F, 6.8589F, 7.75F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, -67.5F).north(20, 31.5F, 22, 30).east(3, 33.5F, 4.5F, 32).south(30, 21.5F, 32, 20).west(6, 33.5F, 7.5F, 32).up(30, 23.5F, 32, 22).down(22, 31.5F, 24, 30),
            new Cube(1.25F, 8.23528F, 6.25F, 3.75F, 9.73528F, 7.75F).north(1, 29.5F, 3.5F, 28).east(12, 33.5F, 13.5F, 32).south(28, 3.5F, 30.5F, 2).west(14, 33.5F, 15.5F, 32).up(6, 29.5F, 8.5F, 28).down(28, 6.5F, 30.5F, 5),
            new Cube(2, 8.48528F, 6.5F, 6, 9.48528F, 7.5F).north(14, 28, 18, 27).east(26, 34, 27, 33).south(18, 28, 22, 27).west(27, 34, 28, 33).up(27, 26, 31, 25).down(22, 28, 26, 27),
            new Cube(2.44757F, 7.37399F, 6.5F, 7.94757F, 8.37399F, 7.5F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, -22.5F).north(21, 26, 26.5F, 25).east(33, 25, 34, 24).south(25, 25, 30.5F, 24).west(33, 26, 34, 25).up(9, 27, 14.5F, 26).down(3, 27, 8.5F, 26),
            new Cube(1.75377F, 5.57918F, 6.5F, 7.25377F, 6.57918F, 7.5F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, -67.5F).north(24, 24, 29.5F, 23).east(33, 14, 34, 13).south(3, 26, 8.5F, 25).west(33, 22, 34, 21).up(15, 26, 20.5F, 25).down(9, 26, 14.5F, 25)
    );

    public static final List<Cube> BOLT = List.of(
            new Cube(6.49264F, -2.0065F, 6.98074F, 17.49264F, 1.9935F, 7.00574F).pivot(7.0172F, 0, 7.00183F).rotation(45, 0, 0).north(0, 0, 11, 4).east(18, 32, 18.5F, 36).south(0, 4, 11, 8).west(32, 18, 32.5F, 22).up(3, 24, 14, 24.5F).down(14, 24, 25, 24.5F),
            new Cube(6.49264F, -2.00391F, 6.99533F, 17.49264F, 1.99609F, 7.02033F).pivot(7.0172F, 0, 7.00183F).rotation(-45, 0, 0).north(0, 8, 11, 12).east(19, 32, 19.5F, 36).south(11, 0, 22, 4).west(20, 32, 20.5F, 36).up(24, 14, 35, 14.5F).down(24, 15, 35, 15.5F)
    );

    public static final List<Cube> GRIP = List.of(
            new Cube(0, -2.25F, 4.75F, 6, 2.25F, 9.25F).north(11, 4, 17, 8.5F).east(17, 4, 21.5F, 8.5F).south(11, 9, 17, 13.5F).west(17, 9, 21.5F, 13.5F).up(0, 12, 6, 16.5F).down(6, 14, 12, 18.5F),
            new Cube(1, -2.4F, 4.6F, 4, 2.4F, 9.4F).north(13, 19, 16, 24).east(12, 14, 17, 19).south(21, 14, 24, 19).west(0, 17, 5, 22).up(21, 19, 24, 24).down(0, 22, 3, 27),
            new Cube(-1.59672F, -2.01349F, 6.5F, 2.40328F, 1.98651F, 7.5F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, 45).north(5, 19, 9, 23).east(5, 27, 6, 31).south(9, 19, 13, 23).west(27, 5, 28, 9).up(6, 27, 10, 28).down(27, 9, 31, 10),
            new Cube(-1.77349F, 0.16328F, 6.25F, 2.72651F, 2.16328F, 7.75F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, 45).north(22, 2, 26.5F, 4).east(3, 30, 4.5F, 32).south(22, 4, 26.5F, 6).west(6, 30, 7.5F, 32).up(22, 10, 26.5F, 11.5F).down(22, 12, 26.5F, 13.5F),
            new Cube(-1.77349F, -2.16328F, 6.25F, 2.72651F, -0.16328F, 7.75F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, -45).north(22, 4, 26.5F, 2).east(3, 32, 4.5F, 30).south(22, 6, 26.5F, 4).west(6, 32, 7.5F, 30).up(22, 13.5F, 26.5F, 12).down(22, 11.5F, 26.5F, 10),
            new Cube(-1.59672F, -1.98651F, 6.5F, 2.40328F, 2.01349F, 7.5F).pivot(7.0172F, 0, 7.00183F).rotation(0, 0, -45).north(5, 23, 9, 19).east(5, 31, 6, 27).south(9, 23, 13, 19).west(27, 9, 28, 5).up(27, 10, 31, 9).down(6, 28, 10, 27)
    );

    public static void render(List<Cube> cubes, PoseStack poseStack, VertexConsumer vc, int light, int overlay, int color)
    {
        for (Cube cube : cubes)
            cube.render(poseStack, vc, light, overlay, color);
    }

    public static class Cube
    {
        float x1;
        float y1;
        float z1;
        float x2;
        float y2;
        float z2;
        float pivotX;
        float pivotY;
        float pivotZ;
        float rotX;
        float rotY;
        float rotZ;
        float[] north;
        float[] east;
        float[] south;
        float[] west;
        float[] up;
        float[] down;

        public Cube(float x1, float y1, float z1, float x2, float y2, float z2)
        {
            this.x1 = x1 / 16;
            this.y1 = y1 / 16;
            this.z1 = z1 / 16;
            this.x2 = x2 / 16;
            this.y2 = y2 / 16;
            this.z2 = z2 / 16;
        }

        public Cube pivot(float x, float y, float z)
        {
            pivotX = x / 16;
            pivotY = y / 16;
            pivotZ = z / 16;
            return this;
        }

        public Cube rotation(float x, float y, float z)
        {
            rotX = x;
            rotY = y;
            rotZ = z;
            return this;
        }

        public Cube north(float u1, float v1, float u2, float v2)
        {
            north = new float[]{u1, v1, u2, v2};
            return this;
        }

        public Cube east(float u1, float v1, float u2, float v2)
        {
            east = new float[]{u1, v1, u2, v2};
            return this;
        }

        public Cube south(float u1, float v1, float u2, float v2)
        {
            south = new float[]{u1, v1, u2, v2};
            return this;
        }

        public Cube west(float u1, float v1, float u2, float v2)
        {
            west = new float[]{u1, v1, u2, v2};
            return this;
        }

        public Cube up(float u1, float v1, float u2, float v2)
        {
            up = new float[]{u1, v1, u2, v2};
            return this;
        }

        public Cube down(float u1, float v1, float u2, float v2)
        {
            down = new float[]{u1, v1, u2, v2};
            return this;
        }

        public void render(PoseStack poseStack, VertexConsumer vc, int light, int overlay, int color)
        {
            poseStack.pushPose();

            //rotates around the pivot, z then y then x
            poseStack.translate(pivotX, pivotY, pivotZ);
            poseStack.mulPose(Axis.ZP.rotationDegrees(rotZ));
            poseStack.mulPose(Axis.YP.rotationDegrees(rotY));
            poseStack.mulPose(Axis.XP.rotationDegrees(rotX));
            poseStack.translate(-pivotX, -pivotY, -pivotZ);

            PoseStack.Pose pose = poseStack.last();

            //corners go top left, bottom left, bottom right, top right seen from outside
            face(vc, pose, north, x2, y2, z1, x2, y1, z1, x1, y1, z1, x1, y2, z1, 0, 0, -1, light, overlay, color);
            face(vc, pose, east, x2, y2, z2, x2, y1, z2, x2, y1, z1, x2, y2, z1, 1, 0, 0, light, overlay, color);
            face(vc, pose, south, x1, y2, z2, x1, y1, z2, x2, y1, z2, x2, y2, z2, 0, 0, 1, light, overlay, color);
            face(vc, pose, west, x1, y2, z1, x1, y1, z1, x1, y1, z2, x1, y2, z2, -1, 0, 0, light, overlay, color);
            face(vc, pose, up, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, 0, 1, 0, light, overlay, color);
            face(vc, pose, down, x1, y1, z2, x1, y1, z1, x2, y1, z1, x2, y1, z2, 0, -1, 0, light, overlay, color);

            poseStack.popPose();
        }

        //uv is in the model's 64x64 space
        private static void face(VertexConsumer vc, PoseStack.Pose pose, float[] uv,
                                 float ax, float ay, float az, float bx, float by, float bz,
                                 float cx, float cy, float cz, float dx, float dy, float dz,
                                 float nx, float ny, float nz, int light, int overlay, int color)
        {
            float u1 = uv[0] / 64;
            float v1 = uv[1] / 64;
            float u2 = uv[2] / 64;
            float v2 = uv[3] / 64;

            vc.addVertex(pose, ax, ay, az).setColor(color).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
            vc.addVertex(pose, bx, by, bz).setColor(color).setUv(u1, v2).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
            vc.addVertex(pose, cx, cy, cz).setColor(color).setUv(u2, v2).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
            vc.addVertex(pose, dx, dy, dz).setColor(color).setUv(u2, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        }
    }
}
