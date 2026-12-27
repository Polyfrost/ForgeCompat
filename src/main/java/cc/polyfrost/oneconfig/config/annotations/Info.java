package cc.polyfrost.oneconfig.config.annotations;

import cc.polyfrost.oneconfig.config.data.InfoType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
@SuppressWarnings("AvoidCommonTypeNames") // OneConfig v0 annotation that mods use
public @interface Info {
    String text();

    InfoType type();

    int size() default 1;

    String category() default "General";

    String subcategory() default "";
}
