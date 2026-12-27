package cc.polyfrost.oneconfig.utils.dsl;

import cc.polyfrost.oneconfig.utils.TickDelay;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;

public final class TickDelayDSLKt {
    private TickDelayDSLKt() {
    }

    public static TickDelay tick(int ticks, Function0<Unit> block) {
        return new TickDelay(block::invoke, ticks);
    }
}
