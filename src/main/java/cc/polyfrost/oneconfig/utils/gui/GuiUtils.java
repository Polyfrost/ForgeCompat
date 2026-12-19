package cc.polyfrost.oneconfig.utils.gui;

import java.util.concurrent.Future;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class GuiUtils {
    private GuiUtils() {
    }

    public static void displayScreen(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        Future<?> _ = mc.submit(() -> mc.setScreen(screen));
    }

    public static void closeScreen() {
        displayScreen(null);
    }
}
