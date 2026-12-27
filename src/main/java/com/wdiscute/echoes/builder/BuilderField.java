package com.wdiscute.echoes.builder;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.function.Function;
import java.util.function.IntFunction;

public record BuilderField<T>(String translationKey, String value, int maxLength, String allowed, @Nullable ResourceKey<? extends Registry<?>> registry, Function<String, T> setter)
{
    //something that can be typed in the level builder
    //the setter turns what was typed into the new version of what has the field, null when it can't be used
    public static <T> BuilderField<T> text(String translationKey, String value, int maxLength, Function<String, T> setter)
    {
        return new BuilderField<>(translationKey, value, maxLength, ".*", null, setter);
    }

    //id from a registry, with suggestions
    public static <T> BuilderField<T> id(String translationKey, String value, ResourceKey<? extends Registry<?>> registry, Function<String, T> setter)
    {
        return new BuilderField<>(translationKey, value, 200, ".*", registry, setter);
    }

    public static <T> BuilderField<T> number(String translationKey, int value, int min, int max, IntFunction<T> setter)
    {
        int maxLength = String.valueOf(max).length();
        if (min < 0)
            maxLength++;

        return new BuilderField<>(translationKey, String.valueOf(value), maxLength, min < 0 ? "-?[0-9]*" : "[0-9]*", null, o ->
        {
            if (!o.matches("-?[0-9]{1,9}")) return null;
            return setter.apply(Mth.clamp(Integer.parseInt(o), min, max));
        });
    }

    //number that can be left empty
    public static <T> BuilderField<T> optionalNumber(String translationKey, int value, int empty, int min, int max, IntFunction<T> setter)
    {
        BuilderField<T> field = number(translationKey, value, min, max, setter);
        return new BuilderField<>(translationKey, value == empty ? "" : field.value, field.maxLength, field.allowed, null, o ->
        {
            if (o.isEmpty()) return setter.apply(empty);
            return field.setter.apply(o);
        });
    }
}
