package com.wdiscute.echoes;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.wdiscute.echoes.compat.IrisCompat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class TimelessSky extends DimensionSpecialEffects.EndEffects
{
    public static ShaderInstance shader;

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness)
    {
        if (isShaderPackInUse()) return super.getBrightnessDependentFogColor(color, brightness);

        //purple of the horizon
        return new Vec3(0.42, 0.29, 0.58);
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockLightRedFlicker, float skyLight, int pixelX, int pixelY, Vector3f colors)
    {
        if (isShaderPackInUse()) return;

        //purple tint, fades out near light sources
        float tint = 1 - pixelX / 15f;
        colors.mul(1 + 0.08f * tint, 1 - 0.32f * tint, 1 + 0.6f * tint);
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix, Camera camera, Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog)
    {
        if (isShaderPackInUse()) return false;
        if (shader == null) return false;
        if (isFoggy) return false;

        //sky hidden by lava, powder snow, blindness or darkness
        if (camera.getFluidInCamera() == FogType.LAVA) return false;
        if (camera.getFluidInCamera() == FogType.POWDER_SNOW) return false;
        if (camera.getEntity() instanceof LivingEntity le)
        {
            if (le.hasEffect(MobEffects.BLINDNESS)) return false;
            if (le.hasEffect(MobEffects.DARKNESS)) return false;
        }

        setupFog.run();

        RenderSystem.getModelViewStack().pushMatrix();
        RenderSystem.getModelViewStack().mul(modelViewMatrix);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(() -> shader);

        //cube around the camera
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);

        //down
        buffer.addVertex(-50, -50, -50);
        buffer.addVertex(50, -50, -50);
        buffer.addVertex(50, -50, 50);
        buffer.addVertex(-50, -50, 50);

        //up
        buffer.addVertex(-50, 50, -50);
        buffer.addVertex(50, 50, -50);
        buffer.addVertex(50, 50, 50);
        buffer.addVertex(-50, 50, 50);

        //north
        buffer.addVertex(-50, -50, -50);
        buffer.addVertex(50, -50, -50);
        buffer.addVertex(50, 50, -50);
        buffer.addVertex(-50, 50, -50);

        //south
        buffer.addVertex(-50, -50, 50);
        buffer.addVertex(50, -50, 50);
        buffer.addVertex(50, 50, 50);
        buffer.addVertex(-50, 50, 50);

        //west
        buffer.addVertex(-50, -50, -50);
        buffer.addVertex(-50, -50, 50);
        buffer.addVertex(-50, 50, 50);
        buffer.addVertex(-50, 50, -50);

        //east
        buffer.addVertex(50, -50, -50);
        buffer.addVertex(50, -50, 50);
        buffer.addVertex(50, 50, 50);
        buffer.addVertex(50, 50, -50);

        BufferUploader.drawWithShader(buffer.buildOrThrow());

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
        return true;
    }

    public static boolean isShaderPackInUse()
    {
        return ModList.get().isLoaded("iris") && IrisCompat.isShaderPackInUse();
    }
}
