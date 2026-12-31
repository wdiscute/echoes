package com.wdiscute.echoes.compat;

import net.irisshaders.iris.api.v0.IrisApi;
import net.neoforged.fml.ModList;

public class IrisCompat
{
    public static boolean isLoaded()
    {
        return ModList.get().isLoaded("iris");
    }

    public static boolean isShaderPackInUse()
    {
        if (!isLoaded()) return false;
        return IrisApi.getInstance().isShaderPackInUse();
    }
}
