package cc.polyfrost.oneconfig.libs.universal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public abstract class UScreen extends Screen {
    public static Screen getCurrentScreen() {
        return Minecraft.getInstance().screen;
    }
}
