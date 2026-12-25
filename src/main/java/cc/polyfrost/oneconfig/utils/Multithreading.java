package cc.polyfrost.oneconfig.utils;

import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class Multithreading {
    public static void runAsync(Runnable runnable) {
        Future<?> _ = org.polyfrost.oneconfig.utils.v1.Multithreading.submit(runnable);
    }

    public static void schedule(Runnable runnable, long delay, TimeUnit timeUnit) {
        org.polyfrost.oneconfig.utils.v1.Multithreading.schedule(runnable, delay, timeUnit);
    }
}
