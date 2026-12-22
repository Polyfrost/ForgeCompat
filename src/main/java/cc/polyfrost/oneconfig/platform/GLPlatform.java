package cc.polyfrost.oneconfig.platform;

import net.minecraft.client.Minecraft;

public interface GLPlatform {
    GLPlatform INSTANCE = new GLPlatform() {
    };

    default float drawText(String text, float x, float y, int color, boolean shadow) {
        return Minecraft.getInstance().font.draw(text, x, y, color, shadow);
    }

    default int getStringWidth(String text) {
        return Minecraft.getInstance().font.width(text);
    }
}
