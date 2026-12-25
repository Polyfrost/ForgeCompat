package cc.polyfrost.oneconfig.libs.universal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

public final class UMinecraft {
    private UMinecraft() {
    }

    public static Minecraft getMinecraft() {
        return Minecraft.getInstance();
    }

    public static Font getFontRenderer() {
        return getMinecraft().font;
    }
}
