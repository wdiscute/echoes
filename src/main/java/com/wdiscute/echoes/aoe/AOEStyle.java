package com.wdiscute.echoes.aoe;

import com.mojang.serialization.Codec;
import com.wdiscute.utils.StringRepresentableAutoForEnums;
import net.minecraft.util.StringRepresentable;

public enum AOEStyle implements StringRepresentableAutoForEnums
{
    EDGE_FADE,
    GLOW_FRONT,
    CLOSING_IN,
    RIPPLES,
    HAZARD,
    SCULK,
    PRISMA,
    ;

    public static final Codec<AOEStyle> CODEC = StringRepresentable.fromEnum(AOEStyle::values);
}
