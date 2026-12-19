package com.wdiscute.echoes.registry;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public interface ECKeyMappings {

    String CATEGORY = "key.categories.echoes";

    KeyMapping EMOTE = new KeyMapping(
            "key.echoes.emote",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_TAB),
            CATEGORY
    );

    //held with the building stick to pick its mode
    KeyMapping BUILDING_WHEEL = new KeyMapping(
            "key.echoes.building_wheel",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_TAB),
            CATEGORY
    );

    //held over an item to show its keywords
    KeyMapping KEYWORDS = new KeyMapping(
            "key.echoes.keywords",
            KeyConflictContext.GUI,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_LEFT_SHIFT),
            CATEGORY
    );
}