package cc.polyfrost.oneconfig.utils;

import cc.polyfrost.oneconfig.events.EventManager;
import cc.polyfrost.oneconfig.events.event.Stage;
import cc.polyfrost.oneconfig.events.event.TickEvent;
import cc.polyfrost.oneconfig.libs.eventbus.Subscribe;

public class TickDelay {
    private final Runnable function;
    private int delay;

    @SuppressWarnings("this-escape") // registered last, once every field is assigned
    public TickDelay(Runnable function, int ticks) {
        this.function = function;
        this.delay = ticks;
        if (ticks < 1) function.run();
        else EventManager.INSTANCE.register(this);
    }

    @Subscribe
    protected void onTick(TickEvent event) {
        if (event.stage != Stage.START || delay-- > 0) return;
        EventManager.INSTANCE.unregister(this);
        function.run();
    }
}
