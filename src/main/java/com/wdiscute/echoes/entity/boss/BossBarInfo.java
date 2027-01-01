package com.wdiscute.echoes.entity.boss;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.UUID;

public interface BossBarInfo
{
    Component getBossName();

    float getBossHealth();

    float getBossMaxHealth();

    //health that slowly catches up, shows what was just lost
    float getBossSmoothHealth(float partial);

    //players that see the bar
    List<UUID> getBossFighters();

    Portrait getBossPortrait();

    //marks on the total health, 0 to 1
    default List<Float> getBossPhases()
    {
        return List.of();
    }

    default boolean isBossImmune()
    {
        return false;
    }

    default boolean isBossEnraged()
    {
        return false;
    }

    //parts are drawn in order, at double size
    record Portrait(ResourceLocation texture, int textureWidth, int textureHeight, List<PortraitPart> parts)
    {

    }

    //x and y are the top left corner in texture pixels, from the middle of the emblem
    record PortraitPart(float x, float y, int u, int v, int width, int height)
    {

    }
}
