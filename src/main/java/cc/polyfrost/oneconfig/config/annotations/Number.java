package cc.polyfrost.oneconfig.config.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
@SuppressWarnings("AvoidCommonTypeNames") // OneConfig v0 annotation that mods use
public @interface Number {
    String name();

    float min();

    float max();

    int step() default 1;

    int size() default 1;

    String description() default "";

    String category() default "General";

    String subcategory() default "";
}
