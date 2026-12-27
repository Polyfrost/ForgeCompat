package cc.polyfrost.oneconfig.events.event;

import net.minecraft.client.gui.screens.Screen;

public class ScreenOpenEvent extends CancellableEvent {
    public final Screen screen;

    public ScreenOpenEvent(Screen screen) {
        this.screen = screen;
    }
}
